CREATE TABLE departments (
    id      BIGINT        GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name    VARCHAR(100)  NOT NULL UNIQUE,
    active  BOOLEAN       NOT NULL DEFAULT TRUE
);

CREATE TABLE users (
    id             BIGINT        GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email          VARCHAR(150)  NOT NULL UNIQUE,
    password_hash  VARCHAR(255)  NOT NULL,
    full_name      VARCHAR(150)  NOT NULL,
    role           VARCHAR(20)   NOT NULL,
    department_id  BIGINT        REFERENCES departments(id),
    active         BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMP     NOT NULL
);

CREATE TABLE refresh_tokens (
    id          BIGINT        GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    token_hash  VARCHAR(255)  NOT NULL UNIQUE,
    user_id     BIGINT        NOT NULL REFERENCES users(id),
    expires_at  TIMESTAMP     NOT NULL,
    revoked     BOOLEAN       NOT NULL DEFAULT FALSE
);
