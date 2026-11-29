CREATE TABLE suppliers (
    id                  BIGINT        GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name                VARCHAR(150)  NOT NULL,
    tax_id              VARCHAR(20)   NOT NULL UNIQUE,
    email               VARCHAR(150)  NOT NULL,
    phone               VARCHAR(20),
    payment_terms_days  INTEGER       NOT NULL,
    status              VARCHAR(20)   NOT NULL,
    created_at          TIMESTAMP     NOT NULL,
    updated_at          TIMESTAMP     NOT NULL
);
