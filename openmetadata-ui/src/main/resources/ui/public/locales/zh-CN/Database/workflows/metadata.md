# 元数据

数据库服务元数据流水线配置。

## 配置

$$section
### 数据库过滤规则 $(id="databaseFilterPattern")

数据库过滤规则用于控制是否将数据库纳入元数据采集。

**包含（Include）**：在 `Include` 字段中添加一组正则表达式，显式包含数据库。OpenMetadata 会包含名称匹配其中任意一条正则的所有数据库，其余数据库将被排除。

例如，若只想包含名称以 `demo` 开头的数据库，可在 include 字段中添加正则 `^demo.*`。

**排除（Exclude）**：在 `Exclude` 字段中添加一组正则表达式，显式排除数据库。OpenMetadata 会排除名称匹配其中任意一条正则的所有数据库，其余数据库将被包含。

例如，若要排除名称中包含 `demo` 的所有数据库，可在 exclude 字段中添加正则 `.*demo.*`。

更多数据库过滤规则示例，请参阅 <a href="https://docs.open-metadata.org/connectors/ingestion/workflows/metadata/filter-patterns/database#database-filter-pattern" target="_blank">此</a> 文档。
$$

$$section
### Schema 过滤规则 $(id="schemaFilterPattern")

Schema 过滤规则用于控制是否将 Schema 纳入元数据采集。

**包含（Include）**：在 `Include` 字段中添加一组正则表达式，显式包含 Schema。OpenMetadata 会包含名称匹配其中任意一条正则的所有 Schema，其余 Schema 将被排除。

例如，若只想包含名称以 `demo` 开头的 Schema，可在 include 字段中添加正则 `^demo.*`。

**排除（Exclude）**：在 `Exclude` 字段中添加一组正则表达式，显式排除 Schema。OpenMetadata 会排除名称匹配其中任意一条正则的所有 Schema，其余 Schema 将被包含。

例如，若要排除名称中包含 `demo` 的所有 Schema，可在 exclude 字段中添加正则 `.*demo.*`。

更多 Schema 过滤规则示例，请参阅 <a href="https://docs.open-metadata.org/connectors/ingestion/workflows/metadata/filter-patterns/database#database-filter-pattern" target="_blank">此</a> 文档。
$$

$$section
### 表过滤规则 $(id="tableFilterPattern")

表过滤规则用于控制是否将表纳入元数据采集。

**包含（Include）**：在 `Include` 字段中添加一组正则表达式，显式包含表。OpenMetadata 会包含名称匹配其中任意一条正则的所有表，其余表将被排除。

例如，若只想包含名称以 `demo` 开头的表，可在 include 字段中添加正则 `^demo.*`。

**排除（Exclude）**：在 `Exclude` 字段中添加一组正则表达式，显式排除表。OpenMetadata 会排除名称匹配其中任意一条正则的所有表，其余表将被包含。

例如，若要排除名称中包含 `demo` 的所有表，可在 exclude 字段中添加正则 `.*demo.*`。

更多表过滤规则示例，请参阅 <a href="https://docs.open-metadata.org/connectors/ingestion/workflows/metadata/filter-patterns/database#table-filter-pattern" target="_blank">此</a> 文档。
$$


$$section
### 存储过程过滤规则 $(id="storedProcedureFilterPattern")

存储过程过滤规则用于控制是否将存储过程纳入元数据采集。

**包含（Include）**：在 `Include` 字段中添加一组正则表达式，显式包含存储过程。OpenMetadata 会包含名称匹配其中任意一条正则的所有存储过程，其余存储过程将被排除。

例如，若只想包含名称以 `sp_` 开头的存储过程，可在 include 字段中添加正则 `^sp_.*`。

**排除（Exclude）**：在 `Exclude` 字段中添加一组正则表达式，显式排除存储过程。OpenMetadata 会排除名称匹配其中任意一条正则的所有存储过程，其余存储过程将被包含。

例如，若要排除名称中包含 `temp` 的所有存储过程，可在 exclude 字段中添加正则 `.*temp.*`。
$$

$$section
### 使用 FQN 进行过滤 $(id="useFqnForFiltering")

当你希望将过滤器应用于完全限定名称（例如 `service_name.db_name.schema_name.table_name`），而不是资产的原始名称（例如 `table_name`）时，请启用此标志。

在多个数据库中存在同名 Schema、或多个 Schema 中存在同名表，而你只想过滤其中某一个时，此标志非常有用。

如何使用此字段的更多示例，请参阅 <a href="https://docs.open-metadata.org/connectors/ingestion/workflows/metadata/filter-patterns/database#table-filter-pattern" target="_blank">此</a> 文档。

$$

$$section
### 包含视图 $(id="includeViews")

通过 `包含视图` 开关控制是否将视图纳入元数据采集。

$$

$$section
### 包含标签  $(id="includeTags")

通过 `包含标签` 开关控制是否将标签纳入元数据采集。

$$

$$section
### 覆盖元数据 $(id="overrideMetadata")

通过 `覆盖元数据` 开关控制是否用从源获取的元数据覆盖 OpenMetadata 服务器中的现有元数据。

若开关为 `启用`，从源获取的元数据将覆盖并替换 OpenMetadata 中的现有元数据。

若开关为 `禁用`，从源获取的元数据不会覆盖 OpenMetadata 服务器中的现有元数据。此时仅会更新 OpenMetadata 中尚未填写值的字段。

这适用于 description、tags、owner 和 displayName 等字段

$$

$$section
### 启用调试日志 $(id="enableDebugLog")

通过 `启用调试日志` 开关将进程的日志级别设为 debug。你可以在服务的采集（Ingestion）页签中查看这些日志，深入排查可能出现的错误。
$$

$$section
### 标记已删除的表 $(id="markDeletedTables")

这是一个可选配置，用于在采集过程中启用表的**软删除**。启用后，仅会软删除已从源端删除的表，并且**仅**作用于当前流水线正在采集的 Schema。

与这些表关联的相关实体（如测试套件或血缘信息）也会被删除。

启用此标志后，以下场景中的表会被软删除。

- 如果未应用任何过滤器，但数据源中删除了某张表，则 OpenMetadata 中的同一张表也会被软删除。
- 如果应用了 `Schema 过滤规则` 来包含 `SchemaA`，则从 `SchemaA` 中删除的任何表也会从 OpenMetadata 中软删除。
- 如果 `TableA` 已经采集到 OpenMetadata，之后你应用 `表过滤规则` 排除 `TableA`，则 `TableA` 会从 OpenMetadata 中被软删除。

启用此标志后，以下场景中的表**不会**被软删除。

- 如果 OpenMetadata 中已经采集了 `SchemaA` 和 `SchemaB`，之后你应用 `Schema 过滤规则` 排除 `SchemaB`，则 `SchemaB` 中的任何表都不会被删除。
- 如果 OpenMetadata 中已经采集了 `SchemaA` 和 `SchemaB`，而本采集流水线应用了 `Schema 过滤规则` 仅包含 `SchemaA`，则从 `SchemaB` 中删除的任何表都不会被删除（因为它被本次采集忽略）。

在这些情况下，你可以在 UI 中手动删除表/Schema。

$$

$$section
### 标记已删除的存储过程 $(id="markDeletedStoredProcedures")
这是一个可选配置，用于在采集过程中启用存储过程的**软删除**。启用后，仅会软删除已从源端删除的存储过程，并且**仅**作用于当前流水线正在采集的 Schema。

与这些存储过程关联的相关实体（如测试套件或血缘信息）也会被删除。

启用此标志后，以下场景中的存储过程会被软删除。

- 如果未应用任何过滤器，但数据源中删除了某个存储过程，则 OpenMetadata 中的同一存储过程也会被软删除。
- 如果应用了 `Schema 过滤规则` 来包含 `SchemaA`，则从 `SchemaA` 中删除的任何存储过程也会从 OpenMetadata 中软删除。
- 如果 `StoredProcedureA` 已经采集到 OpenMetadata，之后你应用 `存储过程过滤规则` 排除 `StoredProcedureA`，则 `StoredProcedureA` 会从 OpenMetadata 中被软删除。

启用此标志后，以下场景中的存储过程**不会**被软删除。

- 如果 OpenMetadata 中已经采集了 `SchemaA` 和 `SchemaB`，之后你应用 `Schema 过滤规则` 排除 `SchemaB`，则 `SchemaB` 中的任何存储过程都不会被删除。
- 如果 OpenMetadata 中已经采集了 `SchemaA` 和 `SchemaB`，而本采集流水线应用了 `Schema 过滤规则` 仅包含 `SchemaA`，则从 `SchemaB` 中删除的任何存储过程都不会被删除（因为它被本次采集忽略）。

在这些情况下，你可以在 UI 中手动删除存储过程/Schema。

$$

$$section
### 视图定义解析超时限制 $(id="viewParsingTimeoutLimit")

指定解析视图定义 SQL 查询以进行血缘分析的超时时间。
$$

$$section
### 重试次数 $(id="retries")

工作流失败时的重试次数。
$$

$$section
### 出错时提示 $(id="raiseOnError")

将工作流标记为失败，或避免抛出异常。
$$
