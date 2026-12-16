import re

from mdm_engine.models import BlockedMatch, ColumnFinding, ColumnSnapshot, ElementMatch
from mdm_engine.rules import ElementRule, RuleSet

CHAR_TYPES = {
    "varchar",
    "char",
    "text",
    "longtext",
    "mediumtext",
    "tinytext",
    "string",
    "nvarchar",
    "character varying",
}
NUMERIC_TYPES = {
    "int",
    "integer",
    "bigint",
    "smallint",
    "tinyint",
    "decimal",
    "numeric",
    "double",
    "float",
    "real",
}


def type_family(data_type: str) -> str:
    base = data_type.lower().split("(", 1)[0].strip()
    if base in CHAR_TYPES:
        return "character"
    if base in NUMERIC_TYPES:
        return "numeric"
    if base in {"datetime", "timestamp", "date", "time"}:
        return "temporal"
    return "other"


def _contains_any(text: str, needles: tuple[str, ...]) -> bool:
    folded = text.lower()
    return any(needle.lower() in folded for needle in needles)


def _name_hit(name: str, patterns: tuple[str, ...]) -> bool:
    return any(re.search(pattern, name, flags=re.IGNORECASE) for pattern in patterns)


def judge(column: ColumnSnapshot, rule: ElementRule) -> ElementMatch | BlockedMatch | None:
    comment = column.comment or ""
    name = column.name or ""
    comment_hit = _contains_any(comment, rule.comment_keywords)
    name_hit = _name_hit(name, rule.name_patterns)
    if comment_hit and _contains_any(comment, rule.comment_exclusions):
        return BlockedMatch(rule.id, "exclusion")
    name_excluded = name_hit and _contains_any(name, rule.name_exclusions)
    if name_excluded:
        name_hit = False
    if not comment_hit and not name_hit:
        if name_excluded:
            return BlockedMatch(rule.id, "exclusion")
        return None
    family = type_family(column.data_type)
    if rule.type_families and family not in rule.type_families:
        return BlockedMatch(rule.id, "type")
    if comment_hit and name_hit:
        evidence = "both"
    elif comment_hit:
        evidence = "comment"
    else:
        evidence = "name"
    return ElementMatch(rule.id, rule.name, evidence)


def recognize(columns: list[ColumnSnapshot], rules: RuleSet) -> list[ColumnFinding]:
    findings = []
    for column in columns:
        matches = []
        blocked = []
        for rule in rules.elements:
            outcome = judge(column, rule)
            if isinstance(outcome, ElementMatch):
                matches.append(outcome)
            elif isinstance(outcome, BlockedMatch):
                blocked.append(outcome)
        findings.append(ColumnFinding(column, tuple(matches), tuple(blocked)))
    return findings


def inherit_same_name(
    findings: list[ColumnFinding],
    reviewed_by_name: dict[str, str],
    rules: RuleSet,
) -> list[ColumnFinding]:
    """Uncommented columns reuse a reviewed decision for the same column name."""
    inherited = []
    for finding in findings:
        if finding.matches or finding.column.comment.strip():
            inherited.append(finding)
            continue
        element_id = reviewed_by_name.get(finding.column.name)
        if not element_id:
            inherited.append(finding)
            continue
        rule = rules.element(element_id)
        match = ElementMatch(rule.id, rule.name, "inherited")
        inherited.append(ColumnFinding(finding.column, (match,), finding.blocked))
    return inherited
