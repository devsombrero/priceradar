ALTER TABLE offers
    ADD CONSTRAINT fk_offers_product
    FOREIGN KEY (product_id)
    REFERENCES products(id)
    ON DELETE CASCADE;

ALTER TABLE price_history
    ADD CONSTRAINT fk_price_history_offer
    FOREIGN KEY (offer_id)
    REFERENCES offers(id)
    ON DELETE CASCADE;

ALTER TABLE watchlist_items
    ADD CONSTRAINT fk_watchlist_items_visitor
    FOREIGN KEY (visitor_id)
    REFERENCES anonymous_visitors(id)
    ON DELETE CASCADE;

ALTER TABLE watchlist_items
    ADD CONSTRAINT fk_watchlist_items_product
    FOREIGN KEY (product_id)
    REFERENCES products(id)
    ON DELETE CASCADE;


CREATE INDEX idx_offers_product_id ON offers(product_id);
CREATE INDEX idx_price_history_offer_id ON price_history(offer_id);
CREATE INDEX idx_watchlist_items_product_id ON watchlist_items(product_id);
CREATE INDEX idx_watchlist_items_visitor_id ON watchlist_items(visitor_id);