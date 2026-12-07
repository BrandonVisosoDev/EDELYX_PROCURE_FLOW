CREATE TABLE supplier_invoices (
    id             BIGINT         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    invoice_number VARCHAR(100)   NOT NULL,
    supplier_id    BIGINT         NOT NULL,
    purchase_order_id BIGINT      NOT NULL,
    issue_date     DATE           NOT NULL,
    due_date       DATE           NOT NULL,
    total_amount   NUMERIC(19, 2) NOT NULL,
    status         VARCHAR(30)    NOT NULL,
    created_at     TIMESTAMP      NOT NULL,
    updated_at     TIMESTAMP      NOT NULL,
    CONSTRAINT uk_invoice_supplier_number UNIQUE (supplier_id, invoice_number),
    CONSTRAINT uk_invoice_purchase_order UNIQUE (purchase_order_id),
    CONSTRAINT chk_supplier_invoices_total CHECK (total_amount > 0),
    CONSTRAINT chk_supplier_invoices_dates CHECK (due_date >= issue_date),
    CONSTRAINT chk_supplier_invoices_status
        CHECK (status IN ('REGISTERED', 'MATCHED', 'MISMATCHED', 'APPROVED_FOR_PAYMENT', 'PAID'))
);

CREATE INDEX idx_supplier_invoices_status_due_date
    ON supplier_invoices (status, due_date);

CREATE TABLE invoice_lines (
    id          BIGINT         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    invoice_id  BIGINT         NOT NULL REFERENCES supplier_invoices(id) ON DELETE CASCADE,
    description VARCHAR(255)   NOT NULL,
    quantity    INTEGER        NOT NULL,
    unit_price  NUMERIC(19, 2) NOT NULL,
    line_total  NUMERIC(19, 2) NOT NULL,
    CONSTRAINT chk_invoice_lines_quantity CHECK (quantity > 0),
    CONSTRAINT chk_invoice_lines_unit_price CHECK (unit_price > 0),
    CONSTRAINT chk_invoice_lines_total CHECK (line_total > 0)
);

CREATE TABLE match_results (
    id               BIGINT         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    invoice_id       BIGINT         NOT NULL REFERENCES supplier_invoices(id),
    status           VARCHAR(20)    NOT NULL,
    difference_amount NUMERIC(19, 2) NOT NULL,
    details          VARCHAR(1000)  NOT NULL,
    checked_at       TIMESTAMP      NOT NULL,
    CONSTRAINT chk_match_results_status CHECK (status IN ('MATCHED', 'MISMATCHED'))
);

CREATE INDEX idx_match_results_invoice_checked
    ON match_results (invoice_id, checked_at DESC);

CREATE TABLE payments (
    id               BIGINT         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    invoice_id       BIGINT         NOT NULL REFERENCES supplier_invoices(id),
    amount           NUMERIC(19, 2) NOT NULL,
    payment_date     DATE           NOT NULL,
    method           VARCHAR(20)    NOT NULL,
    reference        VARCHAR(100)   NOT NULL,
    status           VARCHAR(20)    NOT NULL,
    registered_by_id BIGINT         NOT NULL,
    CONSTRAINT chk_payments_amount CHECK (amount > 0),
    CONSTRAINT chk_payments_method CHECK (method IN ('TRANSFER', 'CHECK', 'CASH')),
    CONSTRAINT chk_payments_status CHECK (status IN ('REGISTERED', 'CANCELLED'))
);

CREATE INDEX idx_payments_invoice_status
    ON payments (invoice_id, status);
