CREATE TABLE categories (
    id BIGSERIAL PRIMARY KEY,
    slug VARCHAR(120) NOT NULL UNIQUE,
    name VARCHAR(160) NOT NULL,
    parent_id BIGINT REFERENCES categories(id) ON DELETE RESTRICT,
    sort_order INT NOT NULL DEFAULT 0
);
ALTER TABLE products ADD COLUMN category_id BIGINT REFERENCES categories(id) ON DELETE SET NULL;
CREATE INDEX idx_categories_parent_sort ON categories(parent_id, sort_order, name);
CREATE INDEX idx_products_category ON products(category_id);

INSERT INTO categories(slug, name, sort_order) VALUES
    ('gemstones', 'Gemstones', 1), ('jewellery', 'Gemstone Jewellery', 2);
INSERT INTO categories(slug, name, parent_id, sort_order)
SELECT child.slug, child.name, parent.id, child.sort_order
FROM (VALUES ('sapphire', 'Sapphire', 1), ('emerald', 'Emerald', 2), ('ruby', 'Ruby', 3),
             ('amethyst', 'Amethyst', 4), ('other-gemstones', 'Other Gemstones', 5))
    AS child(slug, name, sort_order)
CROSS JOIN categories parent WHERE parent.slug = 'gemstones';
