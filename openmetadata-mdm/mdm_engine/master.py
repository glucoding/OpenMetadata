from dataclasses import dataclass

from mdm_engine.models import ColumnFinding, TableSnapshot
from mdm_engine.rules import PrototypeRules, RuleSet

CODE_SUFFIXES = ("_code", "_id", "_no", "_name")
TABLE_PREFIXES = ("basic_", "bs_", "ts_", "gd_", "xt_", "pr_")


@dataclass(frozen=True)
class CodeOwner:
    table: str
    column: str
    referenced_by: int


@dataclass(frozen=True)
class ThemeCandidate:
    theme: str
    table: str
    elements: tuple[str, ...]


@dataclass(frozen=True)
class ProductPair:
    left: str
    right: str
    overlap: float


def _bare_table(name: str) -> str:
    return name.rsplit(".", 1)[-1].lower()


def _token(value: str) -> str:
    text = value.lower()
    for prefix in TABLE_PREFIXES:
        if text.startswith(prefix):
            text = text[len(prefix) :]
            break
    for suffix in CODE_SUFFIXES:
        if text.endswith(suffix) and len(text) > len(suffix):
            text = text[: -len(suffix)]
            break
    return text


def _has_audit(table: TableSnapshot, rules: PrototypeRules) -> bool:
    for column in table.columns:
        if column.name.lower() in rules.audit_columns:
            return True
        if any(word in (column.comment or "") for word in rules.audit_comments):
            return True
    return False


def classify_prototype(table: TableSnapshot, rules: RuleSet) -> str:
    proto = rules.prototypes
    bare = _bare_table(table.name)
    override = proto.overrides.get(bare) or proto.overrides.get(table.name)
    if override:
        return override
    if any(piece in bare for piece in proto.technical_contains):
        return "technical"
    if any(bare.endswith(suffix) for suffix in proto.log_suffixes):
        return "log"
    if any(piece in bare for piece in proto.config_contains) or any(
        bare.endswith(suffix) for suffix in proto.config_suffixes
    ):
        return "config"
    if any(bare.endswith(suffix) for suffix in proto.detail_suffixes):
        return "detail"
    if any(bare.startswith(prefix) for prefix in proto.document_prefixes):
        return "document"
    if any(bare.startswith(prefix) for prefix in proto.entity_prefixes):
        return "entity"
    if _has_audit(table, proto):
        return "document"
    return "other"


def implicit_references(tables: list[TableSnapshot], prototypes: dict[str, str]) -> list[CodeOwner]:
    owners: list[tuple[str, str]] = []
    for table in tables:
        if prototypes.get(table.name) != "entity":
            continue
        bare = _bare_table(table.name)
        for column in table.columns:
            if not (column.primary_key or column.unique):
                continue
            if _token(bare) and _token(bare) == _token(column.name):
                owners.append((table.name, column.name))
    results = []
    for table_name, column_name in owners:
        referenced = 0
        for table in tables:
            if table.name == table_name or table.table_type == "view":
                continue
            if any(column.name == column_name for column in table.columns):
                referenced += 1
        results.append(CodeOwner(table_name, column_name, referenced))
    return results


def _element_ids(table: TableSnapshot, findings: list[ColumnFinding]) -> set[str]:
    found = set()
    keys = {column.key for column in table.columns}
    for finding in findings:
        if finding.column.key not in keys or len(finding.matches) != 1:
            continue
        found.add(finding.matches[0].element_id)
    return found


def themes(
    tables: list[TableSnapshot],
    findings: list[ColumnFinding],
    prototypes: dict[str, str],
    rules: RuleSet,
) -> list[ThemeCandidate]:
    candidates = []
    for table in tables:
        if prototypes.get(table.name) != "entity":
            continue
        present = _element_ids(table, findings)
        for fingerprint in rules.prototypes.fingerprints:
            if not set(fingerprint.all).issubset(present):
                continue
            if fingerprint.any and not set(fingerprint.any).intersection(present):
                continue
            candidates.append(ThemeCandidate(fingerprint.theme, table.name, tuple(sorted(present))))
    return candidates


def _jaccard(left: set[str], right: set[str]) -> float:
    if not left and not right:
        return 1.0
    union = left | right
    if not union:
        return 0.0
    return len(left & right) / len(union)


def product_overlap(tables: list[TableSnapshot], threshold: float) -> list[ProductPair]:
    by_database: dict[str, list[set[str]]] = {}
    for table in tables:
        if table.table_type == "view":
            continue
        by_database.setdefault(table.database, []).append({column.name.lower() for column in table.columns})
    names = sorted(by_database)
    pairs = []
    for index, left in enumerate(names):
        for right in names[index + 1 :]:
            matched = 0
            for columns in by_database[left]:
                if any(_jaccard(columns, other) >= threshold for other in by_database[right]):
                    matched += 1
            total = len(by_database[left])
            pairs.append(ProductPair(left, right, matched / total if total else 0.0))
    return pairs
