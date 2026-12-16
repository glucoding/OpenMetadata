from dataclasses import dataclass, field


LEVELS = ("一般1", "一般2", "一般3", "一般4", "重要", "核心")


def level_index(level: str) -> int:
    try:
        return LEVELS.index(level)
    except ValueError as exc:
        raise ValueError(f"unknown level {level}") from exc


def higher(left: str | None, right: str | None) -> str | None:
    if left is None:
        return right
    if right is None:
        return left
    return left if level_index(left) >= level_index(right) else right


def lower_one(level: str) -> str:
    index = level_index(level)
    return LEVELS[max(0, index - 1)]


@dataclass(frozen=True)
class ColumnSnapshot:
    table: str
    database: str
    name: str
    data_type: str
    comment: str = ""
    primary_key: bool = False
    unique: bool = False

    @property
    def key(self) -> tuple[str, str]:
        return (self.table, self.name)


@dataclass(frozen=True)
class TableSnapshot:
    name: str
    database: str
    comment: str = ""
    table_type: str = "table"
    sources: tuple[str, ...] = ()
    columns: tuple[ColumnSnapshot, ...] = ()


@dataclass(frozen=True)
class ElementMatch:
    element_id: str
    element_name: str
    evidence: str


@dataclass(frozen=True)
class BlockedMatch:
    element_id: str
    reason: str


@dataclass(frozen=True)
class ColumnFinding:
    column: ColumnSnapshot
    matches: tuple[ElementMatch, ...] = ()
    blocked: tuple[BlockedMatch, ...] = ()


@dataclass(frozen=True)
class ColumnGrade:
    column: ColumnSnapshot
    level: str | None
    element_id: str | None
    evidence: str | None
    conflict: bool


@dataclass
class Ledger:
    summaries: list[dict] = field(default_factory=list)
    exceptions: list[dict] = field(default_factory=list)
    important_candidates: list[dict] = field(default_factory=list)


@dataclass(frozen=True)
class WriteOp:
    target: str
    tag: str
    source: str
    state: str
    reason: str
    skipped: str = ""
