CREATE TABLE approval_limits (
    id          BIGINT         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    role        VARCHAR(20)    NOT NULL UNIQUE,
    max_amount  NUMERIC(19, 2) NOT NULL,
    CONSTRAINT chk_approval_limits_role
        CHECK (role IN ('APPROVER', 'ADMIN')),
    CONSTRAINT chk_approval_limits_max_amount
        CHECK (max_amount >= 0)
);

CREATE TABLE purchase_orders (
    id             BIGINT         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    number         VARCHAR(30)    NOT NULL UNIQUE,
    supplier_id    BIGINT         NOT NULL,
    requester_id   BIGINT         NOT NULL,
    department_id  BIGINT         NOT NULL,
    description    VARCHAR(500)   NOT NULL,
    total_amount   NUMERIC(19, 2) NOT NULL,
    status         VARCHAR(30)    NOT NULL,
    created_at     TIMESTAMP      NOT NULL,
    updated_at     TIMESTAMP      NOT NULL,
    CONSTRAINT chk_purchase_orders_total_amount
        CHECK (total_amount >= 0),
    CONSTRAINT chk_purchase_orders_status
        CHECK (status IN ('DRAFT', 'PENDING_APPROVAL', 'APPROVED', 'REJECTED', 'CANCELLED'))
);

CREATE INDEX idx_purchase_orders_requester_status
    ON purchase_orders (requester_id, status);

CREATE TABLE purchase_order_lines (
    id                BIGINT         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    purchase_order_id BIGINT         NOT NULL REFERENCES purchase_orders(id) ON DELETE CASCADE,
    description       VARCHAR(255)   NOT NULL,
    quantity          INTEGER        NOT NULL,
    unit_price        NUMERIC(19, 2) NOT NULL,
    line_total        NUMERIC(19, 2) NOT NULL,
    CONSTRAINT chk_purchase_order_lines_quantity
        CHECK (quantity > 0),
    CONSTRAINT chk_purchase_order_lines_unit_price
        CHECK (unit_price > 0),
    CONSTRAINT chk_purchase_order_lines_total
        CHECK (line_total > 0)
);

CREATE TABLE approval_steps (
    id                BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    purchase_order_id BIGINT       NOT NULL REFERENCES purchase_orders(id) ON DELETE CASCADE,
    approver_id       BIGINT       NOT NULL,
    decision          VARCHAR(20)  NOT NULL,
    comment           VARCHAR(1000),
    decided_at        TIMESTAMP    NOT NULL,
    CONSTRAINT chk_approval_steps_decision
        CHECK (decision IN ('APPROVED', 'REJECTED'))
);

CREATE INDEX idx_approval_steps_order_decided
    ON approval_steps (purchase_order_id, decided_at);
