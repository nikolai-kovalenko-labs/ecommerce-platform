CREATE TABLE categories (
    id   UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE products (
    id          UUID PRIMARY KEY,
    name        VARCHAR(255)   NOT NULL,
    description TEXT,
    price       NUMERIC(12, 2) NOT NULL CHECK (price > 0),
    sku         VARCHAR(64)    NOT NULL UNIQUE,
    category_id UUID           NOT NULL REFERENCES categories (id),
    active      BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ    NOT NULL DEFAULT now()
);

-- Indexes chosen for the filters/sorts exposed by GET /api/products
CREATE INDEX idx_products_category_active ON products (category_id) WHERE active;
CREATE INDEX idx_products_price           ON products (price);
CREATE INDEX idx_products_created_at      ON products (created_at DESC);
CREATE INDEX idx_products_name_lower      ON products (lower(name));
