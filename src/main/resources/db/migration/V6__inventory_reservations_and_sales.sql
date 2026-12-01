ALTER TABLE products ADD COLUMN sold_quantity INT NOT NULL DEFAULT 0 CHECK (sold_quantity >= 0);
ALTER TABLE product_variants ADD COLUMN sold_quantity INT NOT NULL DEFAULT 0 CHECK (sold_quantity >= 0);

CREATE TABLE inventory_reservations (
  id UUID PRIMARY KEY,
  idempotency_key VARCHAR(100) NOT NULL UNIQUE,
  product_id BIGINT NOT NULL REFERENCES products(id),
  variant_id BIGINT REFERENCES product_variants(id),
  quantity INT NOT NULL CHECK (quantity > 0),
  status VARCHAR(20) NOT NULL CHECK (status IN ('ACTIVE','CONFIRMED','RELEASED','EXPIRED')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  expires_at TIMESTAMPTZ NOT NULL,
  completed_at TIMESTAMPTZ
);
CREATE INDEX idx_inventory_reservations_expiry ON inventory_reservations(status, expires_at);
