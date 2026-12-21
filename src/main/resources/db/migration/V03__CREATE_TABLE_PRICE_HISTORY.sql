CREATE TABLE price_history (
    id              UUID PRIMARY KEY,
    offer_id        UUID NOT NULL,
    price           NUMERIC(12, 2),
    recorded_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);