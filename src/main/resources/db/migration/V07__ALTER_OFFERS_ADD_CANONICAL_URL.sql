-- Product pages and image URLs often exceed 255 characters
ALTER TABLE products ALTER COLUMN name TYPE TEXT;
ALTER TABLE products ALTER COLUMN image_url TYPE TEXT;
ALTER TABLE offers ALTER COLUMN product_url TYPE TEXT;

-- Identifies the same product page across URL variations
-- (host without "www.", path without trailing slash, no query string)
ALTER TABLE offers ADD COLUMN canonical_url TEXT;
CREATE UNIQUE INDEX uq_offers_canonical_url ON offers(canonical_url);
