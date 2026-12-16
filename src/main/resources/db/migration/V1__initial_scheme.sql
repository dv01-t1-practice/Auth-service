CREATE TYPE user_role AS ENUM ('USER', 'ADMIN');

CREATE TABLE users (
    id       UUID      PRIMARY KEY,
    email    VARCHAR   NOT NULL UNIQUE,
    password VARCHAR   NOT NULL,
    role     user_role NOT NULL DEFAULT 'USER'
);

CREATE TABLE allowed_emails (
    id         UUID      PRIMARY KEY,
    email      VARCHAR   NOT NULL UNIQUE,
    created_at TIMESTAMP NOT NULL
);

CREATE TABLE sessions (
    id              UUID PRIMARY KEY,
    user_id         UUID NOT NULL REFERENCES users (id),
    user_agent      VARCHAR,
    user_ip_address VARCHAR,
    created_at      TIMESTAMP
);

CREATE TABLE password_reset_codes (
    id         BIGSERIAL  PRIMARY KEY,
    code       VARCHAR(6) NOT NULL,
    expiration TIMESTAMP  NOT NULL,
    user_id    UUID       NOT NULL UNIQUE REFERENCES users(id)
);