-- YNJT MDM grading and master-data discovery result tables
CREATE TABLE IF NOT EXISTS mdm_decision_entity (
    id character varying(36) GENERATED ALWAYS AS ((json ->> 'id'::text)) STORED NOT NULL,
    signaturehash character varying(128) GENERATED ALWAYS AS ((json ->> 'signatureHash'::text)) STORED NOT NULL,
    columnname character varying(256) GENERATED ALWAYS AS ((json ->> 'columnName'::text)) STORED NOT NULL,
    status character varying(32) GENERATED ALWAYS AS ((json ->> 'status'::text)) STORED NOT NULL,
    suggestedlevel character varying(32) GENERATED ALWAYS AS ((json ->> 'suggestedLevel'::text)) STORED,
    evidence character varying(32) GENERATED ALWAYS AS ((json ->> 'evidence'::text)) STORED,
    conflict boolean GENERATED ALWAYS AS (((json ->> 'conflict'::text))::boolean) STORED,
    stale boolean GENERATED ALWAYS AS (((json ->> 'stale'::text))::boolean) STORED,
    updatedat bigint GENERATED ALWAYS AS (((json ->> 'updatedAt'::text))::bigint) STORED NOT NULL,
    json jsonb NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_mdm_decision_signature UNIQUE (signaturehash)
);
CREATE INDEX IF NOT EXISTS idx_mdm_decision_status ON mdm_decision_entity (status);
CREATE INDEX IF NOT EXISTS idx_mdm_decision_level ON mdm_decision_entity (suggestedlevel);
CREATE INDEX IF NOT EXISTS idx_mdm_decision_updated ON mdm_decision_entity (updatedat);

CREATE TABLE IF NOT EXISTS mdm_column_result_entity (
    id character varying(36) GENERATED ALWAYS AS ((json ->> 'id'::text)) STORED NOT NULL,
    decisionid character varying(36) GENERATED ALWAYS AS ((json ->> 'decisionId'::text)) STORED NOT NULL,
    columnfqnhash character varying(768) GENERATED ALWAYS AS ((json ->> 'columnFqnHash'::text)) STORED NOT NULL,
    tablefqn character varying(768) GENERATED ALWAYS AS ((json ->> 'tableFqn'::text)) STORED NOT NULL,
    servicename character varying(256) GENERATED ALWAYS AS ((json ->> 'serviceName'::text)) STORED NOT NULL,
    writebackstatus character varying(32) GENERATED ALWAYS AS ((json ->> 'writebackStatus'::text)) STORED NOT NULL,
    stale boolean GENERATED ALWAYS AS (((json ->> 'stale'::text))::boolean) STORED,
    json jsonb NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_mdm_column_fqn UNIQUE (columnfqnhash)
);
CREATE INDEX IF NOT EXISTS idx_mdm_column_decision ON mdm_column_result_entity (decisionid);
CREATE INDEX IF NOT EXISTS idx_mdm_column_service ON mdm_column_result_entity (servicename);
CREATE INDEX IF NOT EXISTS idx_mdm_column_writeback ON mdm_column_result_entity (writebackstatus);

CREATE TABLE IF NOT EXISTS mdm_table_result_entity (
    id character varying(36) GENERATED ALWAYS AS ((json ->> 'id'::text)) STORED NOT NULL,
    tablefqnhash character varying(768) GENERATED ALWAYS AS ((json ->> 'tableFqnHash'::text)) STORED NOT NULL,
    tablefqn character varying(768) GENERATED ALWAYS AS ((json ->> 'tableFqn'::text)) STORED NOT NULL,
    servicename character varying(256) GENERATED ALWAYS AS ((json ->> 'serviceName'::text)) STORED NOT NULL,
    prototype character varying(64) GENERATED ALWAYS AS ((json ->> 'prototype'::text)) STORED,
    theme character varying(128) GENERATED ALWAYS AS ((json ->> 'theme'::text)) STORED,
    tablelevel character varying(32) GENERATED ALWAYS AS ((json ->> 'tableLevel'::text)) STORED,
    masterstatus character varying(32) GENERATED ALWAYS AS ((json ->> 'masterStatus'::text)) STORED NOT NULL,
    referencedby integer GENERATED ALWAYS AS (((json ->> 'referencedBy'::text))::integer) STORED,
    stale boolean GENERATED ALWAYS AS (((json ->> 'stale'::text))::boolean) STORED,
    json jsonb NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_mdm_table_fqn UNIQUE (tablefqnhash)
);
CREATE INDEX IF NOT EXISTS idx_mdm_table_service ON mdm_table_result_entity (servicename);
CREATE INDEX IF NOT EXISTS idx_mdm_table_prototype ON mdm_table_result_entity (prototype);
CREATE INDEX IF NOT EXISTS idx_mdm_table_master_status ON mdm_table_result_entity (masterstatus);

CREATE TABLE IF NOT EXISTS mdm_rules_state_entity (
    id character varying(36) GENERATED ALWAYS AS ((json ->> 'id'::text)) STORED NOT NULL,
    json jsonb NOT NULL,
    PRIMARY KEY (id)
);
