from dataclasses import dataclass
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parent.parent / "rules"


@dataclass(frozen=True)
class ElementRule:
    id: str
    name: str
    comment_keywords: tuple[str, ...]
    name_patterns: tuple[str, ...]
    name_exclusions: tuple[str, ...]
    comment_exclusions: tuple[str, ...]
    type_families: tuple[str, ...]
    category: str
    default_level: str
    pii: str
    theme: str
    role: str


@dataclass(frozen=True)
class ComboRule:
    id: str
    elements: tuple[str, ...]
    level: str


@dataclass(frozen=True)
class Matrix:
    version: str
    confirmed: bool
    sensitive_floor: str
    combos: tuple[ComboRule, ...]


@dataclass(frozen=True)
class Fingerprint:
    theme: str
    all: tuple[str, ...]
    any: tuple[str, ...]


@dataclass(frozen=True)
class PrototypeRules:
    version: str
    similarity_threshold: float
    technical_contains: tuple[str, ...]
    log_suffixes: tuple[str, ...]
    config_contains: tuple[str, ...]
    config_suffixes: tuple[str, ...]
    detail_suffixes: tuple[str, ...]
    document_prefixes: tuple[str, ...]
    entity_prefixes: tuple[str, ...]
    audit_columns: tuple[str, ...]
    audit_comments: tuple[str, ...]
    overrides: dict[str, str]
    fingerprints: tuple[Fingerprint, ...]


@dataclass(frozen=True)
class RuleSet:
    version: str
    elements: tuple[ElementRule, ...]
    matrix: Matrix
    prototypes: PrototypeRules

    def element(self, element_id: str) -> ElementRule:
        for item in self.elements:
            if item.id == element_id:
                return item
        raise KeyError(element_id)


def _tuple(value) -> tuple:
    if not value:
        return ()
    return tuple(value)


def load_rules(root: Path = ROOT) -> RuleSet:
    elements_doc = yaml.safe_load((root / "elements.yaml").read_text(encoding="utf-8"))
    matrix_doc = yaml.safe_load((root / "matrix.yaml").read_text(encoding="utf-8"))
    prototype_doc = yaml.safe_load((root / "prototypes.yaml").read_text(encoding="utf-8"))
    elements = tuple(
        ElementRule(
            id=item["id"],
            name=item["name"],
            comment_keywords=_tuple(item.get("comment_keywords")),
            name_patterns=_tuple(item.get("name_patterns")),
            name_exclusions=_tuple(item.get("name_exclusions")),
            comment_exclusions=_tuple(item.get("comment_exclusions")),
            type_families=_tuple(item.get("type_families")),
            category=item["category"],
            default_level=item["default_level"],
            pii=item["pii"],
            theme=item["theme"],
            role=item["role"],
        )
        for item in elements_doc["elements"]
    )
    combos = tuple(
        ComboRule(id=item["id"], elements=_tuple(item["elements"]), level=item["level"])
        for item in matrix_doc.get("combos", [])
    )
    fingerprints = tuple(
        Fingerprint(theme=item["theme"], all=_tuple(item.get("all")), any=_tuple(item.get("any")))
        for item in prototype_doc.get("fingerprints", [])
    )
    return RuleSet(
        version=elements_doc["version"],
        elements=elements,
        matrix=Matrix(
            version=matrix_doc["version"],
            confirmed=bool(matrix_doc["confirmed"]),
            sensitive_floor=matrix_doc["sensitive_floor"],
            combos=combos,
        ),
        prototypes=PrototypeRules(
            version=prototype_doc["version"],
            similarity_threshold=float(prototype_doc["similarity_threshold"]),
            technical_contains=_tuple(prototype_doc.get("technical_contains")),
            log_suffixes=_tuple(prototype_doc.get("log_suffixes")),
            config_contains=_tuple(prototype_doc.get("config_contains")),
            config_suffixes=_tuple(prototype_doc.get("config_suffixes")),
            detail_suffixes=_tuple(prototype_doc.get("detail_suffixes")),
            document_prefixes=_tuple(prototype_doc.get("document_prefixes")),
            entity_prefixes=_tuple(prototype_doc.get("entity_prefixes")),
            audit_columns=_tuple(prototype_doc.get("audit_columns")),
            audit_comments=_tuple(prototype_doc.get("audit_comments")),
            overrides=dict(prototype_doc.get("overrides") or {}),
            fingerprints=fingerprints,
        ),
    )
