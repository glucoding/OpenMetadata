-- YNJT MDM grading and master-data discovery result tables
CREATE TABLE IF NOT EXISTS mdm_decision_entity (
    id VARCHAR(36) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.id'))) STORED NOT NULL,
    signatureHash VARCHAR(128) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.signatureHash'))) STORED NOT NULL,
    columnName VARCHAR(256) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.columnName'))) VIRTUAL NOT NULL,
    status VARCHAR(32) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.status'))) VIRTUAL NOT NULL,
    suggestedLevel VARCHAR(32) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.suggestedLevel'))) VIRTUAL,
    evidence VARCHAR(32) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.evidence'))) VIRTUAL,
    conflict TINYINT(1) GENERATED ALWAYS AS (json_extract(json, '$.conflict')) VIRTUAL,
    stale TINYINT(1) GENERATED ALWAYS AS (json_extract(json, '$.stale')) VIRTUAL,
    updatedAt BIGINT UNSIGNED GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.updatedAt'))) VIRTUAL NOT NULL,
    json JSON NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_mdm_decision_signature (signatureHash),
    INDEX idx_mdm_decision_status (status),
    INDEX idx_mdm_decision_level (suggestedLevel),
    INDEX idx_mdm_decision_updated (updatedAt)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS mdm_column_result_entity (
    id VARCHAR(36) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.id'))) STORED NOT NULL,
    decisionId VARCHAR(36) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.decisionId'))) STORED NOT NULL,
    columnFqnHash VARCHAR(768) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.columnFqnHash'))) STORED NOT NULL,
    tableFqn VARCHAR(768) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.tableFqn'))) VIRTUAL NOT NULL,
    serviceName VARCHAR(256) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.serviceName'))) VIRTUAL NOT NULL,
    writebackStatus VARCHAR(32) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.writebackStatus'))) VIRTUAL NOT NULL,
    stale TINYINT(1) GENERATED ALWAYS AS (json_extract(json, '$.stale')) VIRTUAL,
    json JSON NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_mdm_column_fqn (columnFqnHash),
    INDEX idx_mdm_column_decision (decisionId),
    INDEX idx_mdm_column_service (serviceName),
    INDEX idx_mdm_column_writeback (writebackStatus)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS mdm_table_result_entity (
    id VARCHAR(36) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.id'))) STORED NOT NULL,
    tableFqnHash VARCHAR(768) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.tableFqnHash'))) STORED NOT NULL,
    tableFqn VARCHAR(768) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.tableFqn'))) VIRTUAL NOT NULL,
    serviceName VARCHAR(256) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.serviceName'))) VIRTUAL NOT NULL,
    prototype VARCHAR(64) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.prototype'))) VIRTUAL,
    theme VARCHAR(128) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.theme'))) VIRTUAL,
    tableLevel VARCHAR(32) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.tableLevel'))) VIRTUAL,
    masterStatus VARCHAR(32) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.masterStatus'))) VIRTUAL NOT NULL,
    referencedBy INT GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.referencedBy'))) VIRTUAL,
    stale TINYINT(1) GENERATED ALWAYS AS (json_extract(json, '$.stale')) VIRTUAL,
    json JSON NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_mdm_table_fqn (tableFqnHash),
    INDEX idx_mdm_table_service (serviceName),
    INDEX idx_mdm_table_prototype (prototype),
    INDEX idx_mdm_table_master_status (masterStatus)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS mdm_rules_state_entity (
    id VARCHAR(36) GENERATED ALWAYS AS (json_unquote(json_extract(json, '$.id'))) STORED NOT NULL,
    json JSON NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
