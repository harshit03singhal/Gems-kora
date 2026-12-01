CREATE TABLE products (
 id BIGSERIAL PRIMARY KEY, slug VARCHAR(180) NOT NULL UNIQUE, name VARCHAR(250) NOT NULL,
 description TEXT, product_type VARCHAR(20) NOT NULL, status VARCHAR(20) NOT NULL,
 price NUMERIC(12,2) NOT NULL, compare_at_price NUMERIC(12,2), sku VARCHAR(100),
 unique_item BOOLEAN NOT NULL DEFAULT FALSE, featured BOOLEAN NOT NULL DEFAULT FALSE,
 gemstone_species VARCHAR(100), variety VARCHAR(100), carat_weight NUMERIC(8,3),
 shape VARCHAR(80), color VARCHAR(100), origin VARCHAR(100), treatment VARCHAR(100),
 certification_lab VARCHAR(100), certificate_number VARCHAR(100), material VARCHAR(120), jewellery_type VARCHAR(120),
 created_at TIMESTAMPTZ NOT NULL, updated_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_products_status_type ON products(status, product_type);
CREATE INDEX idx_products_price ON products(price);
CREATE TABLE product_media (
 id BIGSERIAL PRIMARY KEY, product_id BIGINT NOT NULL REFERENCES products(id) ON DELETE CASCADE,
 url VARCHAR(1000) NOT NULL, type VARCHAR(10) NOT NULL, alt_text VARCHAR(255), display_order INT NOT NULL DEFAULT 0
);
CREATE TABLE product_variants (
 id BIGSERIAL PRIMARY KEY, product_id BIGINT NOT NULL REFERENCES products(id) ON DELETE CASCADE,
 sku VARCHAR(100) NOT NULL, option_name VARCHAR(120), option_value VARCHAR(120),
 price NUMERIC(12,2) NOT NULL, stock_quantity INT NOT NULL DEFAULT 0, reserved_quantity INT NOT NULL DEFAULT 0,
 CONSTRAINT ck_variant_stock CHECK(stock_quantity >= 0 AND reserved_quantity >= 0 AND reserved_quantity <= stock_quantity)
);
