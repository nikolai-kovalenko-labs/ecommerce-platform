CREATE TABLE payments (
    id                 UUID PRIMARY KEY,
    order_id           UUID           NOT NULL,
    user_id            UUID           NOT NULL,
    user_email         VARCHAR(255)   NOT NULL,
    amount             NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
    status             VARCHAR(20)    NOT NULL,
    provider_reference VARCHAR(100),
    failure_reason     VARCHAR(500),
    created_at         TIMESTAMPTZ    NOT NULL,
    updated_at         TIMESTAMPTZ    NOT NULL,
    version            BIGINT         NOT NULL DEFAULT 0,
    -- idempotency: exactly one payment per order, no matter how often the event is delivered
    CONSTRAINT uq_payments_order UNIQUE (order_id)
);
CREATE INDEX idx_payments_user ON payments (user_id);
