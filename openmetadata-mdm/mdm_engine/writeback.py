from mdm_engine.models import ColumnGrade, WriteOp

MANUAL = "Manual"


def target_of(grade: ColumnGrade) -> str:
    return f"{grade.column.table}.{grade.column.name}"


def plan_writes(
    grades: list[ColumnGrade],
    approved_targets: set[str],
    existing: list[dict],
    rule_version: str,
) -> list[WriteOp]:
    """Plan catalog writes. Does not call the platform."""
    manual_targets = {
        item["target"] for item in existing if item.get("source") == MANUAL
    }
    existing_auto = {
        (item["target"], item.get("tag"), item.get("state"), item.get("reason"))
        for item in existing
        if item.get("source") != MANUAL
    }
    operations = []
    for grade in grades:
        if grade.level is None or grade.element_id is None:
            continue
        target = target_of(grade)
        if target not in approved_targets:
            continue
        if target in manual_targets:
            operations.append(
                WriteOp(target, grade.level, "Automated", "Confirmed", "", skipped="manual")
            )
            continue
        reason = f"{grade.element_id}@{rule_version};evidence={grade.evidence}"
        fingerprint = (target, grade.level, "Confirmed", reason)
        if fingerprint in existing_auto:
            continue
        operations.append(WriteOp(target, grade.level, "Automated", "Confirmed", reason))
    return operations
