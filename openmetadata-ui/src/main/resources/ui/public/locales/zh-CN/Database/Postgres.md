# Postgres

本节提供 PostgreSQL 连接器的使用指南与参考。

## 要求

$$note
请注意，我们仅支持官方仍在维护的 Postgres 版本。版本列表可在 <a href="https://www.postgresql.org/support/versioning/" target="_blank">此处</a> 查看。
$$

### 元数据提取

OpenMetadata 主要通过以下两个来源从 PostgreSQL 提取元数据：

#### PostgreSQL 系统目录（`pg_*`）

连接器主要使用 PostgreSQL 的系统目录表和视图来提取元数据，包括：
- `pg_class` - 表、视图及其他关系的信息
- `pg_namespace` - Schema 信息
- `pg_attribute` - 列信息
- `pg_description` - 数据库对象的注释
- `pg_constraint` - 约束信息
- `pg_database` - 数据库信息
- `pg_tables` - 表的所有者与元数据
- `pg_partitioned_table` - 分区信息
- `pg_policy` - 行级安全策略
- `pg_sequence` - 序列信息
- `pg_attrdef` - 列的默认值
- `pg_proc` - 存储过程与函数
- `pg_user` - 用户信息
- `pg_stat_statements` - 查询统计（用于使用情况与血缘）

读取上述绝大多数系统目录**无需额外授权**，默认任何已连接用户均可读取。**例外**：访问 `pg_stat_statements` 需要 `pg_read_all_stats` 角色（详见下方 [使用情况与血缘](#使用情况与血缘) 一节）。

#### INFORMATION_SCHEMA 视图

连接器还会访问 `information_schema.tables` 和 `information_schema.columns` 视图。在 PostgreSQL 中，`INFORMATION_SCHEMA` 视图会自动过滤，仅展示当前用户有权限的对象。

**重要**：要提取完整元数据，请确保 OpenMetadata 所用用户对需要发现的 Schema 和对象拥有相应权限。`INFORMATION_SCHEMA` 本身无需显式 `GRANT`，但用户必须对 Schema 拥有 `USAGE` 权限，才能看到其中的对象：

```sql
-- Grant USAGE on schemas to allow metadata extraction
GRANT USAGE ON SCHEMA your_schema TO your_user;

-- For multiple schemas, repeat for each schema you want to discover
GRANT USAGE ON SCHEMA schema1, schema2, schema3 TO your_user;
```

如果只想提取特定表的元数据而不授予过宽的权限，可以为单表授予 `SELECT`。不过，仅做元数据提取时，对 Schema 授予 `USAGE` 通常就足够了。

### 数据剖析与数据质量

执行 Profiler 工作流或数据质量测试时，用户需要对将要剖析/测试的表/Schema 拥有 `SELECT` 权限。Profiler 工作流的更多设置说明见 <a href="https://docs.open-metadata.org/how-to-guides/data-quality-observability/profiler/workflow" target="_blank">此处</a>，数据质量测试见 <a href="https://docs.open-metadata.org/connectors/ingestion/workflows/data-quality" target="_blank">此处</a>。

```sql
-- Grant SELECT for profiling and data quality tests
GRANT SELECT ON ALL TABLES IN SCHEMA your_schema TO your_user;
```

### 使用情况与血缘

从 Postgres 提取血缘和使用情况时，我们基于 `pg_stat_statements` 表进行分析。官方说明见 <a href="https://www.postgresql.org/docs/current/pgstatstatements.html#id-1.11.7.39.6" target="_blank">文档</a>。

另一个值得注意的点见这篇 Stack Overflow <a href="https://stackoverflow.com/questions/50803147/what-is-the-timeframe-for-pg-stat-statements" target="_blank">问答</a>。

简要总结：
- `pg_stat_statements` 本身不包含时间维度数据。
- 它会展示自上次重置以来的所有查询（可通过 `pg_stat_statements_reset()` 重置）。

因此，提取使用情况和血缘时，查询日志时长没有影响，真正起作用的是查询条数限制。

**若需提取使用情况和血缘，请为用户授予 `pg_read_all_stats` 权限：**

```sql
GRANT pg_read_all_stats TO your_user;
```

### 所需授权汇总

以下是为 OpenMetadata 创建用户的完整示例：

```sql
-- Create user
CREATE USER openmetadata_user WITH PASSWORD 'your_password';

-- Grant connection to database
GRANT CONNECT ON DATABASE your_database TO openmetadata_user;

-- Grant USAGE on schemas for metadata extraction
-- Repeat for each schema you want OpenMetadata to discover
GRANT USAGE ON SCHEMA schema1, schema2, schema3 TO openmetadata_user;

-- For profiling and data quality (optional, only if needed)
-- Repeat for each schema where you want to run profiling/tests
GRANT SELECT ON ALL TABLES IN SCHEMA schema1 TO openmetadata_user;
GRANT SELECT ON ALL TABLES IN SCHEMA schema2 TO openmetadata_user;

-- For usage and lineage extraction (optional, only if needed)
GRANT pg_read_all_stats TO openmetadata_user;
```

更多 Postgres 连接器信息见 <a href="https://docs.open-metadata.org/connectors/database/postgres" target="_blank">文档</a>。

## 连接详情

$$section
### 连接驱动 $(id="scheme")

SQLAlchemy 驱动 scheme 选项。
$$

$$section
### 用户名 $(id="username")

用于连接 Postgres 的用户名。该用户应具有读取 Postgres 中全部元数据的权限。
$$


$$section
### 认证配置 $(id="authType")
认证配置有以下类型：
- 基本认证（Basic Auth）。
- 基于 IAM 的认证。
- 基于 Azure 的认证。

用户可以使用 `Basic Authentication`（即密码）认证 Postgres 实例，**或者**使用 `IAM based Authentication` 连接 AWS 相关服务，**或者**使用 `Azure Based Authentication` 连接 Azure 相关服务。
$$

## 基本认证
$$section
### 密码 $(id="password")

用于连接 Postgres 的密码。
$$

## IAM 认证配置

$$section
### AWS Access Key ID $(id="awsAccessKeyId")

与 AWS 交互时，需要提供 AWS 安全凭证，以验证身份以及是否有权访问所请求的资源。AWS 使用这些安全凭证对请求进行认证和授权（<a href="https://docs.aws.amazon.com/IAM/latest/UserGuide/security-creds.html" target="_blank">文档</a>）。

访问密钥由两部分组成：
1. Access Key ID（例如 `AKIAIOSFODNN7EXAMPLE`），
2. 以及 Secret Access Key（例如 `wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY`）。

必须同时使用 Access Key ID 和 Secret Access Key 才能认证请求。

关于如何管理访问密钥，更多信息见 <a href="https://docs.aws.amazon.com/IAM/latest/UserGuide/id_credentials_access-keys.html" target="_blank">此处</a>
$$

$$section
### AWS Secret Access Key $(id="awsSecretAccessKey")

Secret Access Key（例如 `wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY`）。
$$

$$section
### AWS Region $(id="awsRegion")

每个 AWS Region 都是一个独立的地理区域，AWS 在其中集群部署数据中心（<a href="https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/Concepts.RegionsAndAvailabilityZones.html" target="_blank">文档</a>）。

由于 AWS 可在多个 Region 中部署实例，我们需要知道你要访问的服务所属的 Region。

请注意，配置连接时 AWS Region 是唯一的必填参数。以编程方式连接服务时，还可以通过多种方式提取并使用其余 AWS 配置。关于如何配置凭证，更多信息见 <a href="https://boto3.amazonaws.com/v1/documentation/api/latest/guide/credentials.html#configuring-credentials" target="_blank">此处</a>。
$$

$$section
### AWS Session Token $(id="awsSessionToken")

如果使用临时凭证访问服务，除了填写 AWS Access Key ID 和 AWS Secret Access Key 外，还需要提供 AWS Session Token。

更多信息见 <a href="https://docs.aws.amazon.com/IAM/latest/UserGuide/id_credentials_temp_use-resources.html" target="_blank">Using temporary credentials with AWS resources</a>。
$$

$$section
### Endpoint URL $(id="endPointURL")

要以编程方式连接 AWS 服务，需要使用 endpoint。*endpoint* 是 AWS Web 服务的入口 URL。AWS SDK 和 AWS Command Line Interface（AWS CLI）会自动使用各服务在对应 AWS Region 中的默认 endpoint。你也可以为 API 请求指定备用 endpoint。

更多信息见 <a href="https://docs.aws.amazon.com/general/latest/gr/rande.html" target="_blank">AWS service endpoints</a>。
$$

$$section
### Profile 名称 $(id="profileName")

命名 Profile 是一组可应用于 AWS CLI 命令的设置和凭证。指定 Profile 运行命令时，将使用该组设置和凭证。可以在 config 和 credentials 文件中存储多个命名 Profile。

如果希望使用 `default` 以外的 Profile，请填写此字段。

关于 AWS CLI 命名 Profile 的更多信息见 <a href="https://docs.aws.amazon.com/cli/latest/userguide/cli-configure-profiles.html" target="_blank">Named profiles for the AWS CLI</a>。
$$

$$section
### Assume Role ARN $(id="assumeRoleArn")

通常，你会在本账户内或跨账户访问时使用 `AssumeRole`。在此字段中填写另一账户策略的 `ARN`（Amazon Resource Name）。

若要访问其他账户中的角色，用户还必须拥有该账户管理员委派的权限。管理员需要附加一项策略，允许用户对该角色的 `ARN` 调用 `AssumeRole`。

如果要使用 `AssumeRole`，此字段为必填。

更多信息见 <a href="https://docs.aws.amazon.com/STS/latest/APIReference/API_AssumeRole.html" target="_blank">AssumeRole</a>。
$$

$$section
### Assume Role Session Name $(id="assumeRoleSessionName")

所承担角色会话的标识符。当同一角色被不同主体或出于不同原因承担时，使用 Role Session Name 唯一标识该会话。

默认使用名称 `OpenMetadataSession`。

关于 Role Session Name 的更多信息见 <a href="https://docs.aws.amazon.com/STS/latest/APIReference/API_AssumeRole.html#:~:text=An%20identifier%20for%20the%20assumed%20role%20session." target="_blank">Role Session Name</a>。
$$

$$section
### Assume Role Source Identity $(id="assumeRoleSourceIdentity")

调用 `AssumeRole` 操作的主体所指定的源身份。你可以在 AWS CloudTrail 日志中使用源身份信息，判断是谁通过该角色执行了操作。

更多信息见 <a href="https://docs.aws.amazon.com/STS/latest/APIReference/API_AssumeRole.html#:~:text=Required%3A%20No-,SourceIdentity,-The%20source%20identity" target="_blank">Source Identity</a>。
$$

$$section
### Bucket 名称 $(id="bucketName")

Data Lake 中的 Bucket 名称是用于组织和存储数据对象的唯一标识符。

它类似于文件夹名称，但用于对象存储而非文件存储。
$$

$$section
### Prefix $(id="prefix")

数据源的 Prefix 是指数据路径的前缀部分，用于标识数据的来源。

它用于在容器内组织和分类数据，帮助用户更轻松地定位和访问所需数据。
$$

## Azure 认证配置

$$section
### Client ID $(id="clientId")

服务账户的唯一标识符。获取该值时，请查看服务账户密钥文件中与 `client_id` 键对应的值。
$$

$$section
### Client Secret $(id="clientSecret")
获取 Client Secret 的步骤如下：

1. 登录 <a href="https://ms.portal.azure.com/#allservices" target="_blank">Microsoft Azure</a>。
2. 搜索 `App registrations` 并选择 `App registrations link`。
3. 选择本连接所使用的 `Azure AD` 应用。
4. 在 `Manage` 下，选择 `Certificates & secrets`。
5. 在 `Client secrets` 下，选择 `New client secret`。
6. 在 `Add a client secret` 弹出窗口中，为应用密钥填写说明，选择过期时间，然后选择 `Add`。
7. 在 `Client secrets` 部分，复制新创建应用密钥的 `Value` 列中的字符串。

$$

$$section
### Tenant ID $(id="tenantId")

获取 Tenant ID 的步骤如下：

1. 登录 <a href="https://ms.portal.azure.com/#allservices" target="_blank">Microsoft Azure</a>。
2. 搜索 `App registrations` 并选择 `App registrations link`。
3. 选择用于 Power BI 的 `Azure AD` 应用。
4. 在 `Overview` 部分，复制 `Directory (tenant) ID`。
$$

$$section
### 存储账户名称 $(id="accountName")

存储账户的账户名称
$$

$$section
### Key Vault 名称 $(id="vaultName")

Key Vault 名称
$$

$$section
### Scopes $(id="scopes")

要让 OM 通过你的 Azure AD 应用使用 Trino Auth API，需要添加 Scope
1. 登录 <a href="https://ms.portal.azure.com/#allservices" target="_blank">Microsoft Azure</a>。
2. 搜索 `App registrations` 并选择 `App registrations link`。
3. 选择用于 Trino 的 `Azure AD` 应用。
4. 在 `Expose an API` 部分，复制 `Application ID URI`
5. 确保该 URI 以 `/.default` 结尾；如果没有，可以手动追加
$$

$$section
### 主机和端口 $(id="hostPort")

该参数指定 Postgres 实例的主机和端口，格式为 `hostname:port` 字符串。例如，可以将 hostPort 参数设置为 `localhost:5432`。

如果 OpenMetadata 采集运行在 Docker 中，而服务托管在 `localhost` 上，请将值设为 `host.docker.internal:5432`。
$$

$$section
### 数据库 $(id="database")

要连接的初始 Postgres 数据库。如果希望采集所有数据库，请将 `ingestAllDatabases` 设为 true。
$$

$$section
### SSL 模式 $(id="sslMode")

连接 Postgres 数据库时使用的 SSL Mode。例如 `prefer`、`verify-ca`、`allow` 等。
$$
$$note
如果使用 `IAM auth`，请选择 `allow`（推荐）或其他符合你场景的选项。
$$

$$section
### SSL CA $(id="caCertificate")
用于 SSL 校验的 CA 证书（`sslrootcert`）。
$$
$$note
Postgres 只需要 CA Certificate
$$
$$section
### 分类名称 $(id="classificationName")

默认情况下，OpenMetadata 中的 Postgres 策略标签归类在 `PostgresPolicyTags` 名称下。你也可以为这些标签创建自定义分类名称。采集 Postgres 数据后，自定义分类名称会出现在标签页面的分类列表中。
$$

$$section
### 采集所有数据库 $(id="ingestAllDatabases")

勾选后，工作流将采集集群中的所有数据库。未勾选时，工作流仅采集上方所设数据库中的表。
$$

$$section
### 连接参数 $(id="connectionArguments")

连接时可以发送给服务的额外连接参数，例如安全或协议相关配置。
$$

$$section
### 连接选项 $(id="connectionOptions")

连接时用于构建 URL、并发送给服务的额外连接选项。
$$

$$section
### 默认数据库过滤规则 $(id="databaseFilterPattern")

仅包含/排除名称匹配该模式的数据库的正则表达式。
$$

$$section
### 默认 Schema 过滤规则 $(id="schemaFilterPattern")

仅包含/排除名称匹配该模式的 Schema 的正则表达式。
$$

$$section
### 默认表过滤规则 $(id="tableFilterPattern")

仅包含/排除名称匹配该模式的表的正则表达式。
$$

$$section
### 查询语句来源 $(id="queryStatementSource")

用于查询日志的视图或表的完全限定名称。未提供时，默认使用 `pg_stat_statements`。

当无法直接访问 `pg_stat_statements` 时，可用此字段配置自定义视图（例如 `my_schema.custom_pg_stat_statements`）。在安全策略要求通过自定义视图暴露 `pg_stat_statements` 内容、而不是授予直接访问权限的环境中，这一配置非常有用。

自定义视图必须包含与 `pg_stat_statements` 相同的列（`query`、`dbid`、`userid`，以及取决于 Postgres 版本的 `total_exec_time` 或 `total_time`）。
$$


$$section
### 默认存储过程过滤规则 $(id="storedProcedureFilterPattern")
仅包含/排除名称匹配该模式的存储过程的正则表达式。
$$
