CREATE TABLE users (
    id            UUID PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(255) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE user_roles (
    user_id       UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role          VARCHAR(32) NOT NULL,
    PRIMARY KEY (user_id, role)
);
