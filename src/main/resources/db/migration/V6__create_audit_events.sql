CREATE TABLE audit_events (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    entity_type VARCHAR(50)   NOT NULL,
    entity_id   BIGINT        NOT NULL,
    action      VARCHAR(80)   NOT NULL,
    user_id     BIGINT        NOT NULL,
    occurred_at TIMESTAMP     NOT NULL,
    details     VARCHAR(1000) NOT NULL
);

CREATE INDEX idx_audit_entity
    ON audit_events (entity_type, entity_id, occurred_at);

CREATE INDEX idx_audit_occurred
    ON audit_events (occurred_at);
