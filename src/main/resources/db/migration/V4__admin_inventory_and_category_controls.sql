ALTER TABLE categories ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE products ADD COLUMN track_inventory BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE products ADD COLUMN low_stock_threshold INT NOT NULL DEFAULT 2;
CREATE TABLE inventory_adjustments (
 id BIGSERIAL PRIMARY KEY,
 product_id BIGINT NOT NULL REFERENCES products(id) ON DELETE CASCADE,
 variant_id BIGINT REFERENCES product_variants(id) ON DELETE CASCADE,
 quantity_before INT NOT NULL,
 quantity_after INT NOT NULL,
 adjustment INT NOT NULL,
 reason VARCHAR(500) NOT NULL,
 actor VARCHAR(160) NOT NULL,
 created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
 CONSTRAINT ck_inventory_adjustment_quantity CHECK(quantity_before >= 0 AND quantity_after >= 0)
);
CREATE INDEX idx_inventory_adjustments_product_date ON inventory_adjustments(product_id, created_at DESC);
