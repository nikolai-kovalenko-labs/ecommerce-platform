CREATE TABLE inventory_items (
    product_id UUID PRIMARY KEY,
    available  INT         NOT NULL CHECK (available >= 0),
    reserved   INT         NOT NULL DEFAULT 0 CHECK (reserved >= 0),
    version    BIGINT      NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE stock_reservations (
    id         UUID PRIMARY KEY,
    order_id   UUID        NOT NULL,
    product_id UUID        NOT NULL REFERENCES inventory_items (product_id),
    quantity   INT         NOT NULL CHECK (quantity > 0),
    status     VARCHAR(20) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- idempotency: an order reserves a given product at most once
    CONSTRAINT uq_reservation_order_product UNIQUE (order_id, product_id)
);
CREATE INDEX idx_reservations_order_status ON stock_reservations (order_id, status);
