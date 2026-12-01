ALTER TABLE products ADD COLUMN stock_quantity INT NOT NULL DEFAULT 0;
ALTER TABLE products ADD COLUMN reserved_quantity INT NOT NULL DEFAULT 0;
ALTER TABLE products ADD CONSTRAINT ck_product_stock CHECK (
    stock_quantity >= 0 AND reserved_quantity >= 0 AND reserved_quantity <= stock_quantity
);

-- Development catalog used to make a fresh local database browseable.
INSERT INTO products(slug, name, description, product_type, status, price, compare_at_price, sku,
    unique_item, featured, gemstone_species, variety, carat_weight, shape, color, origin, treatment,
    certification_lab, certificate_number, category_id, stock_quantity, reserved_quantity, created_at, updated_at)
SELECT demo.slug, demo.name, demo.description, demo.product_type, 'ACTIVE', demo.price, demo.compare_at_price,
    demo.sku, demo.unique_item, demo.featured, demo.species, demo.variety, demo.carat_weight, demo.shape,
    demo.color, demo.origin, demo.treatment, demo.lab, demo.certificate, category.id,
    demo.stock_quantity, 0, NOW(), NOW()
FROM (VALUES
    ('natural-blue-sapphire-demo', 'Natural Blue Sapphire', 'An individually selected oval blue sapphire from Sri Lanka.', 'GEMSTONE', 18500.00, 22000.00, 'GQ-SAP-001', TRUE, TRUE, 'Corundum', 'Blue Sapphire', 2.140, 'Oval', 'Blue', 'Sri Lanka', 'Heat treated', 'GIA', 'GQ-DEMO-SAP-001', 'sapphire', 1),
    ('natural-emerald-demo', 'Natural Emerald', 'A vivid green emerald with a classic oval cut.', 'GEMSTONE', 24500.00, 28000.00, 'GQ-EMR-002', TRUE, TRUE, 'Beryl', 'Emerald', 1.820, 'Oval', 'Green', 'Zambia', 'Oiled', 'IGI', 'GQ-DEMO-EMR-002', 'emerald', 1),
    ('natural-ruby-demo', 'Natural Ruby', 'A richly colored cushion cut ruby.', 'GEMSTONE', 32000.00, NULL, 'GQ-RBY-003', TRUE, FALSE, 'Corundum', 'Ruby', 1.250, 'Cushion', 'Red', 'Mozambique', 'Heat treated', NULL, NULL, 'ruby', 1),
    ('natural-amethyst-demo', 'Natural Amethyst', 'A violet pear cut amethyst for collectors and designers.', 'GEMSTONE', 5400.00, NULL, 'GQ-AMT-004', FALSE, FALSE, 'Quartz', 'Amethyst', 5.100, 'Pear', 'Violet', 'Brazil', 'None', NULL, NULL, 'amethyst', 8),
    ('green-tourmaline-demo', 'Green Tourmaline', 'A bright green round tourmaline available in a small batch.', 'GEMSTONE', 12800.00, NULL, 'GQ-TRM-005', FALSE, TRUE, 'Tourmaline', 'Green Tourmaline', 2.060, 'Round', 'Green', 'Brazil', 'None', NULL, NULL, 'other-gemstones', 4),
    ('gold-gemstone-pendant-demo', 'Gemstone Pendant', 'A gold toned gemstone pendant offered in multiple chain lengths.', 'JEWELLERY', 8900.00, NULL, 'GQ-JWL-006', FALSE, TRUE, NULL, NULL, NULL, 'Oval', 'Gold', NULL, NULL, NULL, NULL, 'jewellery', 0)
) AS demo(slug, name, description, product_type, price, compare_at_price, sku, unique_item, featured,
    species, variety, carat_weight, shape, color, origin, treatment, lab, certificate, category_slug, stock_quantity)
JOIN categories category ON category.slug = demo.category_slug
WHERE NOT EXISTS (SELECT 1 FROM products existing WHERE existing.slug = demo.slug);

INSERT INTO product_variants(product_id, sku, option_name, option_value, price, stock_quantity, reserved_quantity)
SELECT p.id, 'GQ-JWL-006-16', 'Chain length', '16 inch', p.price, 3, 0
FROM products p WHERE p.slug = 'gold-gemstone-pendant-demo'
  AND NOT EXISTS (SELECT 1 FROM product_variants v WHERE v.sku = 'GQ-JWL-006-16');
INSERT INTO product_variants(product_id, sku, option_name, option_value, price, stock_quantity, reserved_quantity)
SELECT p.id, 'GQ-JWL-006-18', 'Chain length', '18 inch', p.price + 500, 2, 0
FROM products p WHERE p.slug = 'gold-gemstone-pendant-demo'
  AND NOT EXISTS (SELECT 1 FROM product_variants v WHERE v.sku = 'GQ-JWL-006-18');
