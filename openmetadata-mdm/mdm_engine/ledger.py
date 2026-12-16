from mdm_engine.models import ColumnFinding, ColumnGrade, Ledger

IMPORTANT = {"重要", "核心"}


def build_ledger(findings: list[ColumnFinding], grades: list[ColumnGrade]) -> Ledger:
    grade_by_key = {grade.column.key: grade for grade in grades}
    grouped: dict[tuple[str, str], list[ColumnFinding]] = {}
    for finding in findings:
        grouped.setdefault((finding.column.name, finding.column.comment or ""), []).append(finding)
    ledger = Ledger()
    for (name, comment), group in sorted(grouped.items()):
        element_ids = {match.element_id for finding in group for match in finding.matches}
        conflict = any(len(finding.matches) > 1 for finding in group) or len(element_ids) > 1
        columns = [finding.column for finding in group]
        sample = grade_by_key[columns[0].key]
        row = {
            "column": name,
            "comment": comment,
            "count": len(group),
            "tables": [column.table for column in columns],
            "element_id": sample.element_id,
            "evidence": sample.evidence,
            "level": sample.level,
            "conflict": conflict,
        }
        if not sample.element_id and not conflict:
            continue
        if conflict or sample.evidence == "name":
            ledger.exceptions.append({**row, "reason": "conflict" if conflict else "name_only"})
        else:
            ledger.summaries.append(row)
        if sample.level in IMPORTANT and sample.element_id and not conflict:
            ledger.important_candidates.append(row)
    return ledger
