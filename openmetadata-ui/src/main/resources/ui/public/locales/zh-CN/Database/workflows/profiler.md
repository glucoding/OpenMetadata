# 数据剖析

此工作流用于剖析表资产，并洞察其结构（计算的指标例如：`max`、`min`、`mean` 等。完整列表见 <a href="https://docs.open-metadata.org/how-to-guides/data-quality-observability/profiler/metrics" target="_blank">此处</a>）。

建议在创建 Profiler 工作流之前先阅读 <a href="https://docs.open-metadata.org/how-to-guides/data-quality-observability/profiler/workflow#profiler-best-practices" target="_blank">最佳实践</a>，以避免流水线运行过久和意外费用。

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
### 启用调试日志 $(id="enableDebugLog")

通过 `启用调试日志` 开关将进程的日志级别设为 debug。你可以在服务的采集（Ingestion）页签中查看这些日志，深入排查可能出现的错误。
$$

$$section
### 包含视图 $(id="includeViews")
启用后，Profiler 会为视图类型实体计算指标。请注意，这可能对 Profiler 性能产生负面影响。
$$

$$section
### 使用 FQN 过滤视图 $(id="useFqnForFiltering")
当你希望将过滤器应用于完全限定名称（例如 `service_name.db_name.schema_name.table_name`），而不是资产的原始名称（例如 `table_name`）时，请启用此标志。

在多个数据库中存在同名 Schema、或多个 Schema 中存在同名表，而你只想过滤其中某一个时，此标志非常有用。

如何使用此字段的更多示例，请参阅 <a href="https://docs.open-metadata.org/connectors/ingestion/workflows/metadata/filter-patterns/database#table-filter-pattern" target="_blank">此</a> 文档。
$$

$$section
### 剖析采样类型 $(id="profileSampleType")
采样类型可设为以下之一：

* **百分比（Percentage）**：按百分比对表采样（例如表有 100 行，采样百分比设为 50% 时，Profiler 会使用 50 行随机数据计算指标）。
* **行数（Row Count）**：按行数对表采样（例如表有 100 行，行数设为 10 时，Profiler 会使用 10 行随机数据计算指标）。
$$

$$section
### 剖析采样 $(id="profileSample")
计算 Profiler 指标时用于采样的数据百分比或行数。默认（即留空）时，Profiler 会对整表运行。
$$

$$section
### 采样方法类型 $(id="samplingMethodType")

**该参数对 Postgres 和 Snowflake 生效**

采样方法类型可设为 **BERNOULLI** 或 **SYSTEM**。只有支持这两种采样方法的数据库才会采用此设置。选择 **BERNOULLI** 时，即使 **剖析采样** 设为较小的值，仍会扫描表中的全部行；但其限制比 **SYSTEM** 更少。更多信息请参考对应服务的文档。

如果未选择任何选项，默认值为 **BERNOULLI**。
$$

$$section
### 线程数 $(id="threadCount")
计算 Profiler 指标时使用的线程数。数值过高可能对性能产生负面影响。

建议使用默认值，除非你对多线程有较好理解，且数据库能够处理多个并发连接。
$$

$$section
### 超时（秒） $(id="timeoutSeconds")

该值设定针对一张表的剖析任务在中断执行并转入下一张表之前应等待的时长。

需要注意的是，Profiler 会等待挂起的查询**终止**后才会结束本次执行。如果剖析任务存在挂起风险，还应在数据库引擎上设置查询/连接超时。Profiler 超时的默认值为 12 小时。
$$

$$section
### 随机采样 $(id="randomizedSample")

**当剖析采样类型为 ROWS 时，该参数生效**

使用 ROWS 采样类型时，选择是否对样本进行随机化。非随机采样的计算速度更快。

默认值为 `True`
$$

$$section
### 指标 $(id="metrics")

选择 Profiler 应计算的指标。默认会选中一组标准指标。如有需要，可以添加开销较高的指标（例如 `histogram` 或 `cardinalityDistribution`）；也可以移除不需要的指标以加快剖析速度。
$$

$$section
### 重试次数 $(id="retries")

工作流失败时的重试次数。
$$

$$section
### 出错时提示 $(id="raiseOnError")

将工作流标记为失败，或避免抛出异常。
$$
