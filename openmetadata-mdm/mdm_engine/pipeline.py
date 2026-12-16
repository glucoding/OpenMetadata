from dataclasses import dataclass

from mdm_engine.grade import apply_combos, grade_columns, grade_tables
from mdm_engine.ledger import Ledger, build_ledger
from mdm_engine.master import CodeOwner, ProductPair, ThemeCandidate, classify_prototype, implicit_references, product_overlap, themes
from mdm_engine.models import ColumnGrade, ColumnSnapshot, TableSnapshot
from mdm_engine.recognize import inherit_same_name, recognize
from mdm_engine.rules import RuleSet, load_rules


@dataclass
class RunResult:
    findings: list
    grades: list[ColumnGrade]
    table_levels: dict[str, str | None]
    prototypes: dict[str, str]
    references: list[CodeOwner]
    theme_candidates: list[ThemeCandidate]
    product_pairs: list[ProductPair]
    ledger: Ledger
    rule_version: str = ""


def columns_of(tables: list[TableSnapshot]) -> list[ColumnSnapshot]:
    columns = []
    for table in tables:
        columns.extend(table.columns)
    return columns


def run(
    tables: list[TableSnapshot],
    rules: RuleSet | None = None,
    reviewed_by_name: dict[str, str] | None = None,
) -> RunResult:
    rules = rules or load_rules()
    findings = recognize(columns_of(tables), rules)
    if reviewed_by_name:
        findings = inherit_same_name(findings, reviewed_by_name, rules)
    grades = apply_combos(tables, grade_columns(findings, rules), findings, rules)
    prototypes = {table.name: classify_prototype(table, rules) for table in tables}
    return RunResult(
        findings=findings,
        grades=grades,
        table_levels=grade_tables(tables, grades),
        prototypes=prototypes,
        references=implicit_references(tables, prototypes),
        theme_candidates=themes(tables, findings, prototypes, rules),
        product_pairs=product_overlap(tables, rules.prototypes.similarity_threshold),
        ledger=build_ledger(findings, grades),
        rule_version=rules.version,
    )
