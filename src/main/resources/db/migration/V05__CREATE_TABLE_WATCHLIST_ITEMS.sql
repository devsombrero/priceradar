CREATE TABLE watchlist_items (
    id              UUID PRIMARY KEY,
    visitor_id      UUID NOT NULL,
    product_id      UUID NOT NULL,
    target_price    NUMERIC(12, 2),
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);