ALTER TABLE product_media
  ALTER COLUMN type TYPE VARCHAR(20),
  ADD COLUMN media_role VARCHAR(30) NOT NULL DEFAULT 'GALLERY',
  ADD COLUMN cloudinary_public_id VARCHAR(512),
  ADD COLUMN cloudinary_asset_id VARCHAR(128),
  ADD COLUMN cloudinary_resource_type VARCHAR(10),
  ADD COLUMN cloudinary_delivery_type VARCHAR(20),
  ADD COLUMN original_filename VARCHAR(255),
  ADD COLUMN mime_type VARCHAR(120),
  ADD COLUMN file_size BIGINT,
  ADD COLUMN is_primary BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN certificate_lab VARCHAR(120),
  ADD COLUMN certificate_number VARCHAR(120),
  ADD COLUMN document_reference VARCHAR(255),
  ADD COLUMN verification_url VARCHAR(1000),
  ADD COLUMN certificate_public BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

WITH ranked_images AS (
  SELECT id, product_id, ROW_NUMBER() OVER (PARTITION BY product_id ORDER BY display_order, id) AS position
  FROM product_media WHERE type = 'IMAGE'
)
UPDATE product_media media
SET is_primary = ranked.position = 1,
    media_role = CASE WHEN ranked.position = 1 THEN 'PRIMARY_IMAGE' ELSE 'GALLERY' END
FROM ranked_images ranked WHERE ranked.id = media.id;

UPDATE product_media SET media_role = 'PRODUCT_DEMO' WHERE type = 'VIDEO';
UPDATE product_media SET media_role = 'CERTIFICATE' WHERE type = 'CERTIFICATE';

ALTER TABLE product_media ADD CONSTRAINT ck_product_media_size CHECK (file_size IS NULL OR file_size >= 0);
ALTER TABLE product_media ADD CONSTRAINT ck_product_media_type CHECK (type IN ('IMAGE','VIDEO','CERTIFICATE'));
CREATE UNIQUE INDEX uq_product_media_primary_image ON product_media(product_id) WHERE is_primary = TRUE;
CREATE UNIQUE INDEX uq_product_media_cloudinary_asset ON product_media(cloudinary_asset_id) WHERE cloudinary_asset_id IS NOT NULL;
CREATE INDEX idx_product_media_product_order ON product_media(product_id, display_order, id);
CREATE INDEX idx_product_media_public_id ON product_media(cloudinary_public_id) WHERE cloudinary_public_id IS NOT NULL;
