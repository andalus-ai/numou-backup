CREATE TABLE IF NOT EXISTS numou_backup_idempotency (
    tenant_id             varchar(128) NOT NULL,
    operation_type        varchar(128) NOT NULL,
    idempotency_key       varchar(200) NOT NULL,
    claimant_id           uuid NOT NULL,
    request_fingerprint   varchar(71) NOT NULL,
    status                varchar(16) NOT NULL CHECK (status IN ('IN_PROGRESS', 'COMPLETED')),
    fencing_token         bigint NOT NULL CHECK (fencing_token > 0),
    lease_expires_at      timestamptz NOT NULL,
    record_expires_at     timestamptz NOT NULL,
    completed_operation_id varchar(256),
    updated_at            timestamptz NOT NULL,
    PRIMARY KEY (tenant_id, operation_type, idempotency_key),
    CHECK ((status = 'COMPLETED' AND completed_operation_id IS NOT NULL)
        OR (status = 'IN_PROGRESS' AND completed_operation_id IS NULL))
);

CREATE INDEX IF NOT EXISTS idx_numou_backup_idempotency_expiry
    ON numou_backup_idempotency (record_expires_at);
