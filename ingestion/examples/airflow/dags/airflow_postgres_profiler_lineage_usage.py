#  Copyright 2025 Collate
#  Licensed under the Collate Community License, Version 1.0 (the "License");
#  you may not use this file except in compliance with the License.
#  You may obtain a copy of the License at
#  https://github.com/open-metadata/OpenMetadata/blob/main/ingestion/LICENSE
#  Unless required by applicable law or agreed to in writing, software
#  distributed under the License is distributed on an "AS IS" BASIS,
#  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
#  See the License for the specific language governing permissions and
#  limitations under the License.

"""
Postgres Profiler, Lineage, and Usage DAGs.

These DAGs are paused on creation. Update hostPort / credentials to match
your Postgres instance, then unpause in Airflow. Query lineage and usage
read pg_stat_statements (or equivalent query logs); profiler samples table data.
"""

from datetime import datetime, timedelta

import yaml
from airflow import DAG

try:
    from airflow.operators.python import PythonOperator
except ModuleNotFoundError:
    from airflow.operators.python_operator import PythonOperator

from metadata.workflow.metadata import MetadataWorkflow
from metadata.workflow.profiler import ProfilerWorkflow
from metadata.workflow.usage import UsageWorkflow

default_args = {
    "owner": "user_name",
    "email": ["username@org.com"],
    "email_on_failure": False,
    "retries": 3,
    "retry_delay": timedelta(seconds=10),
    "execution_timeout": timedelta(minutes=60),
}

OM_SERVER = """
  openMetadataServerConfig:
    hostPort: http://openmetadata-server:8585/api
    authProvider: openmetadata
    securityConfig:
      jwtToken: "eyJraWQiOiJHYjM4OWEtOWY3Ni1nZGpzLWE5MmotMDI0MmJrOTQzNTYiLCJ0eXAiOiJKV1QiLCJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJhZG1pbiIsImlzQm90IjpmYWxzZSwiaXNzIjoib3Blbi1tZXRhZGF0YS5vcmciLCJpYXQiOjE2NjM5Mzg0NjIsImVtYWlsIjoiYWRtaW5Ab3Blbm1ldGFkYXRhLm9yZyJ9.tS8um_5DKu7HgzGBzS1VTA5uUjKWOCU0B_j08WXBiEC0mr0zNREkqVfwFDD-d24HlNEbrqioLsBuFRiwIWKc1m_ZlVQbG7P36RUxhuv2vbSp80FKyNM-Tj93FDzq91jsyNmsQhyNv_fNr3TXfzzSPjHt8Go0FMMP66weoKMgW2PbXlhVKwEuXUHyakLLzewm9UMeQaEiRzhiTMU3UkLXcKbYEJJvfNFcLwSl9W8JCO_l0Yj3ud-qt_nQYEZwqW6u5nfdQllN133iikV4fM5QZsMCnm8Rq1mvLR0y9bmJiD7fwM1tmJ791TUWqmKaTnP49U493VanKpUAfzIiOiIbhg"
"""

PG_CONNECTION = """
      type: Postgres
      username: openmetadata_user
      authType:
        password: openmetadata_password
      hostPort: localhost:5432
      database: pagila
      sslMode: disable
      connectionOptions: {}
      connectionArguments: {}
"""

profiler_config = f"""
source:
  type: postgres
  serviceName: local_postgres
  serviceConnection:
    config:
{PG_CONNECTION}
  sourceConfig:
    config:
      type: Profiler
      schemaFilterPattern:
        excludes:
        - "^information_schema$"
        - "^pg_catalog$"
processor:
  type: "orm-profiler"
  config: {{}}
sink:
  type: metadata-rest
  config: {{}}
workflowConfig:
{OM_SERVER}
"""

lineage_config = f"""
source:
  type: postgres-lineage
  serviceName: local_postgres
  serviceConnection:
    config:
{PG_CONNECTION}
  sourceConfig:
    config:
      type: DatabaseLineage
      queryLogDuration: 1
      resultLimit: 10000
sink:
  type: metadata-rest
  config: {{}}
workflowConfig:
{OM_SERVER}
"""

usage_config = f"""
source:
  type: postgres-usage
  serviceName: local_postgres
  serviceConnection:
    config:
{PG_CONNECTION}
  sourceConfig:
    config:
      type: DatabaseUsage
      queryLogDuration: 1
processor:
  type: query-parser
  config: {{}}
stage:
  type: table-usage
  config:
    filename: /tmp/postgres_usage
bulkSink:
  type: metadata-usage
  config:
    filename: /tmp/postgres_usage
workflowConfig:
{OM_SERVER}
"""


def _run_workflow(workflow):
    workflow.execute()
    workflow.raise_from_status()
    workflow.print_status()
    workflow.stop()


def run_postgres_profiler():
    workflow = ProfilerWorkflow.create(yaml.safe_load(profiler_config))
    _run_workflow(workflow)


def run_postgres_lineage():
    workflow = MetadataWorkflow.create(yaml.safe_load(lineage_config))
    _run_workflow(workflow)


def run_postgres_usage():
    workflow = UsageWorkflow.create(yaml.safe_load(usage_config))
    _run_workflow(workflow)


with DAG(
    "postgres_profiler",
    default_args=default_args,
    description="Profile Postgres tables and push metrics to OpenMetadata",
    start_date=datetime(2024, 1, 1),
    schedule=timedelta(days=1),
    is_paused_upon_creation=True,
    catchup=False,
) as postgres_profiler_dag:
    PythonOperator(
        task_id="run_postgres_profiler",
        python_callable=run_postgres_profiler,
    )

with DAG(
    "postgres_lineage",
    default_args=default_args,
    description="Extract Postgres query lineage and push to OpenMetadata",
    start_date=datetime(2024, 1, 1),
    schedule=timedelta(days=1),
    is_paused_upon_creation=True,
    catchup=False,
) as postgres_lineage_dag:
    PythonOperator(
        task_id="run_postgres_lineage",
        python_callable=run_postgres_lineage,
    )

with DAG(
    "postgres_usage",
    default_args=default_args,
    description="Extract Postgres query usage and push to OpenMetadata",
    start_date=datetime(2024, 1, 1),
    schedule=timedelta(days=1),
    is_paused_upon_creation=True,
    catchup=False,
) as postgres_usage_dag:
    PythonOperator(
        task_id="run_postgres_usage",
        python_callable=run_postgres_usage,
    )
