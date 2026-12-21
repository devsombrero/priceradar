CREATE TABLE offers (
    id              UUID PRIMARY KEY,
    product_id      UUID NOT NULL,
    store_name      VARCHAR(100),
    product_url     VARCHAR(255),
    current_price   NUMERIC(12, 2),
    currency        VARCHAR(255),
    last_checked_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);