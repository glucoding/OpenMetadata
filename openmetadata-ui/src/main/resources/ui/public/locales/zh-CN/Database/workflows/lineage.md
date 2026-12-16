# 血缘

从数据库服务提取血缘信息，是通过提取该服务上执行过的查询并解析它们完成的。

根据服务类型，这些查询可能来自查询历史表（例如 Snowflake 中的 `query_history`），或通过 API 调用获取（例如 Databricks 或 Athena）。

$$note

请注意，要找到血缘信息，需要先运行元数据工作流，将表采集到 OpenMetadata。我们会用查询中识别出的表名，与 OpenMetadata 中已有的信息进行匹配。

$$

## 配置

$$section
### 数据库过滤规则 $(id="databaseFilterPattern")

仅获取名称匹配该模式的数据库的正则表达式。可用它在血缘处理中包含或排除特定数据库。
$$

$$section
### Schema 过滤规则 $(id="schemaFilterPattern")

仅获取名称匹配该模式的 Schema 的正则表达式。这有助于将血缘处理聚焦到数据库中的特定 Schema。
$$

$$section
### 表过滤规则 $(id="tableFilterPattern")

包含或排除名称匹配该模式的表/视图的正则表达式。

**注意：** 目前该过滤器仅在处理视图血缘时应用于视图。它会过滤哪些视图会被纳入血缘提取。
$$

$$section
### 存储过程过滤规则 $(id="storedProcedureFilterPattern")

仅获取名称匹配该模式的存储过程的正则表达式。可用它控制对哪些存储过程进行血缘分析。
$$

$$section
### 启用调试日志 $(id="enableDebugLog")

通过 `启用调试日志` 开关将进程的日志级别设为 debug。你可以在服务的采集（Ingestion）页签中查看这些日志，深入排查可能出现的错误。
$$

$$section
### 查询日志时长 $(id="queryLogDuration")

该值为**天数**，用于过滤历史查询。例如，今天是 `2023/04/19`，若将该值设为 2，则会列出从 `2023/04/17` 到 `2023/04/19`（含当天）的查询。默认值为 1 天。
$$

$$section
### 查询日志文件路径 $(id="queryLogFilePath")

用于设置查询日志文件路径的配置。当你希望从文件而不是数据库的查询历史表中读取查询时，此配置非常有用。
$$

$$section
### 结果限制 $(id="resultLimit")

从查询历史中处理的最大记录数。该值的作用相当于：

```sql
SELECT xyz FROM query_history limit <resultLimit>
```

该值优先于 `查询日志时长`。默认值为 1000。
$$

$$section
### 查询解析超时限制 $(id="parsingTimeoutLimit")

指定解析 SQL 查询以进行血缘分析的超时时间（秒）。默认值为 300 秒（5 分钟）。
$$

$$section
### 查询解析器类型 $(id="type")

选择用于血缘提取的 SQL 解析器：
- **Auto**（默认）：自动先尝试 SqlGlot，失败则回退到 SqlFluff，再回退到 SqlParse。推荐以获得最佳效果。
- **SqlGlot**：高性能解析器，方言支持较好。失败时回退到 SqlParse。
- **SqlFluff**：功能全面但较慢的解析器，方言支持较强。失败时回退到 SqlParse。
$$

$$section
### 过滤条件 $(id="filterCondition")

我们会在相应数据源的查询历史表上执行查询，以进行查询分析并提取血缘和使用情况信息。当你希望将某些查询排除在此次分析之外时，此字段会很有用。你可以在此指定一个 SQL 条件，该条件会应用于查询历史结果集。

例如：`query_text not ilike '--- metabase query %'`

更多过滤条件示例，请参阅 <a href="https://docs.open-metadata.org/connectors/ingestion/workflows/usage/filter-query-set" target="_blank">此</a> 文档。
$$

$$section
### 覆盖视图血缘 $(id="overrideViewLineage")

通过 `覆盖视图血缘` 开关控制是否覆盖现有的视图血缘。启用后，新发现的血缘将替换视图上的任何现有血缘。默认值为 `false`。
$$

$$section
### 处理视图血缘 $(id="processViewLineage")

通过 `处理视图血缘` 开关控制是否处理视图血缘。启用时（默认），OpenMetadata 会分析视图定义以提取血缘信息。默认值为 `true`。
$$

$$section
### 处理查询血缘 $(id="processQueryLineage")

通过 `处理查询血缘` 开关控制是否根据查询历史处理查询血缘。启用时（默认），OpenMetadata 会分析历史查询以构建血缘关系。默认值为 `true`。
$$

$$section
### 处理存储过程血缘 $(id="processStoredProcedureLineage")

通过 `处理存储过程血缘` 开关控制是否处理存储过程血缘。启用时（默认），OpenMetadata 会分析存储过程以提取血缘信息。默认值为 `true`。
$$

$$section
### 线程数 $(id="threads")

并行采集血缘时使用的线程数。增大该值可以加快处理速度，但会消耗更多资源。最小值为 1。默认值为 `1`。
$$

$$section
### 处理跨库血缘 $(id="processCrossDatabaseLineage")

通过 `处理跨库血缘` 开关控制是否处理不同数据库之间的表血缘。启用后，OpenMetadata 可以跟踪不同数据库中表之间的血缘关系。默认值为 `false`。
$$

$$section
### 跨库服务名称 $(id="crossDatabaseServiceNames")

处理跨库血缘时要包含的数据库服务名称列表。启用 `处理跨库血缘` 时必须填写。请指定应纳入跨库血缘分析的服务名称。

示例：`database_service_1`、`database_service_2`
$$

$$section
### 启用临时表血缘 $(id="enableTempTableLineage")

通过 `启用临时表血缘` 开关处理临时表和瞬态表的血缘（尤其适用于 Snowflake）。启用后，OpenMetadata 会跟踪涉及临时表的血缘，否则这些表可能会被忽略。默认值为 `false`。
$$

$$section
### 增量血缘处理 $(id="incrementalLineageProcessing")

通过 `增量血缘处理` 开关控制是否增量处理血缘。启用时（默认），OpenMetadata 仅处理自上次运行以来新增或变更的查询，从而提升性能。默认值为 `true`。
$$
