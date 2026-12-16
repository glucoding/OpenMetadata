from mdm_engine.models import ColumnFinding, ColumnGrade, TableSnapshot, higher, lower_one
from mdm_engine.rules import RuleSet


def _chosen(finding: ColumnFinding):
    if len(finding.matches) != 1:
        return None
    return finding.matches[0]


def grade_columns(findings: list[ColumnFinding], rules: RuleSet) -> list[ColumnGrade]:
    grades = []
    for finding in findings:
        conflict = len(finding.matches) > 1
        chosen = _chosen(finding)
        if chosen is None:
            grades.append(ColumnGrade(finding.column, None, None, None, conflict))
            continue
        rule = rules.element(chosen.element_id)
        level = rule.default_level
        if rule.pii == "sensitive":
            level = higher(level, rules.matrix.sensitive_floor)
        if chosen.evidence == "name":
            level = lower_one(level)
        grades.append(ColumnGrade(finding.column, level, chosen.element_id, chosen.evidence, False))
    return grades


def apply_combos(
    tables: list[TableSnapshot],
    grades: list[ColumnGrade],
    findings: list[ColumnFinding],
    rules: RuleSet,
) -> list[ColumnGrade]:
    elements_by_table: dict[str, set[str]] = {}
    for finding in findings:
        if len(finding.matches) != 1:
            continue
        elements_by_table.setdefault(finding.column.table, set()).add(finding.matches[0].element_id)
    raised = {grade.column.key: grade for grade in grades}
    for table in tables:
        present = elements_by_table.get(table.name, set())
        for combo in rules.matrix.combos:
            if not set(combo.elements).issubset(present):
                continue
            for column in table.columns:
                grade = raised.get(column.key)
                if grade is None or grade.element_id not in combo.elements:
                    continue
                raised[column.key] = ColumnGrade(
                    grade.column,
                    higher(grade.level, combo.level),
                    grade.element_id,
                    grade.evidence,
                    grade.conflict,
                )
    return [raised[grade.column.key] for grade in grades]


def grade_tables(
    tables: list[TableSnapshot],
    grades: list[ColumnGrade],
) -> dict[str, str | None]:
    by_table: dict[str, str | None] = {table.name: None for table in tables}
    for grade in grades:
        if grade.level is None:
            continue
        by_table[grade.column.table] = higher(by_table.get(grade.column.table), grade.level)
    changed = True
    while changed:
        changed = False
        for table in tables:
            if table.table_type != "view":
                continue
            current = by_table.get(table.name)
            for source in table.sources:
                lifted = higher(current, by_table.get(source))
                if lifted != current:
                    current = lifted
                    changed = True
            by_table[table.name] = current
    return by_table
