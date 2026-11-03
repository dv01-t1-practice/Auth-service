CREATE TABLE users (
    id          UUID    PRIMARY KEY,
    email       VARCHAR NOT NULL UNIQUE,
    password    VARCHAR NOT NULL,
    is_verified BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE sessions (
    id              UUID PRIMARY KEY,
    user_id         UUID REFERENCES users (id) NOT NULL,
    user_agent      VARCHAR,
    user_ip_address VARCHAR,
    created_at      TIMESTAMP
);

CREATE TABLE email_codes (
    id         BIGSERIAL  PRIMARY KEY,
    code       VARCHAR(6) NOT NULL,
    expiration TIMESTAMP  NOT NULL,
    user_id    UUID       NOT NULL UNIQUE
);

CREATE TABLE password_reset_codes (
    id         BIGSERIAL  PRIMARY KEY,
    code       VARCHAR(6) NOT NULL,
    expiration TIMESTAMP  NOT NULL,
    user_id    UUID       NOT NULL UNIQUE
);