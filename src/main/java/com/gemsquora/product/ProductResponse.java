package com.gemsquora.product;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ProductResponse(
        Long id, String slug, String name, String description, ProductType productType, ProductStatus status,
        BigDecimal price, BigDecimal compareAtPrice, String currency, String sku, boolean uniqueItem, boolean trackInventory, int lowStockThreshold,
        boolean featured, String gemstoneSpecies, String variety, BigDecimal caratWeight,
        String shape, String clarity, String cut, String dimensions, String color, String origin, String treatment, String certificationLab,
        String certificateNumber, String material, String jewelleryType, String shortDescription, CategorySummary category, boolean available,
        int stockQuantity, int reservedQuantity, int soldQuantity, int availableQuantity,
        List<Media> media, List<Variant> variants, Instant createdAt) {
    public static ProductResponse from(Product product) {
        return from(product, false);
    }
    public static ProductResponse from(Product product, boolean adminView) {
        List<Media> media = product.getMedia().stream()
                .sorted(java.util.Comparator.comparingInt(ProductMedia::getDisplayOrder))
                .map(m -> Media.from(m, adminView)).toList();
        List<Variant> variants = product.getVariants().stream()
                .map(v -> new Variant(v.getId(), v.getSku(), v.getOptionName(), v.getOptionValue(), v.getPrice(),
                        v.getStockQuantity(), v.getReservedQuantity(), v.getSoldQuantity(),
                        Math.max(0, v.getStockQuantity() - v.getReservedQuantity()))).toList();
        int availableQuantity = variants.isEmpty()
                ? Math.max(0, product.getStockQuantity() - product.getReservedQuantity())
                : variants.stream().mapToInt(Variant::availableQuantity).sum();
        boolean available = product.getStatus() == ProductStatus.ACTIVE
                && (!product.isTrackInventory() || availableQuantity > 0);
        com.gemsquora.category.Category c = product.getCategory();
        CategorySummary category = c == null ? null : new CategorySummary(c.getSlug(), c.getName());
        return new ProductResponse(product.getId(), product.getSlug(), product.getName(), product.getDescription(),
                product.getProductType(), product.getStatus(), product.getPrice(), product.getCompareAtPrice(), product.getCurrency(), product.getSku(),
                product.isUniqueItem(), product.isTrackInventory(), product.getLowStockThreshold(), product.isFeatured(), product.getGemstoneSpecies(), product.getVariety(),
                product.getCaratWeight(), product.getShape(), product.getClarity(), product.getCut(), product.getDimensions(), product.getColor(), product.getOrigin(),
                product.getTreatment(), product.getCertificationLab(), product.getCertificateNumber(),
                product.getMaterial(), product.getJewelleryType(), product.getShortDescription(), category, available,
                product.getStockQuantity(), product.getReservedQuantity(), product.getSoldQuantity(), availableQuantity,
                media, variants, product.getCreatedAt());
    }
    public record CategorySummary(String slug, String name) {}
    public record Media(Long id, String url, String thumbnailUrl, String highResolutionUrl, MediaType type,
                        MediaRole role, String altText, int displayOrder, boolean primary, String mimeType, Long fileSize,
                        String certificateLab, String certificateNumber, String documentReference,
                        String verificationUrl, boolean certificatePublic) {
        static Media from(ProductMedia media, boolean adminView) {
            boolean certificateVisible = media.getType() == MediaType.CERTIFICATE && (adminView || media.isCertificatePublic());
            String url = media.getType() == MediaType.CERTIFICATE ? (adminView && media.getCloudinaryPublicId() == null ? media.getUrl() : null) : media.getUrl();
            String thumb = media.getType() == MediaType.IMAGE ? optimize(media, "c_fill,w_480,h_480") : null;
            String high = media.getType() == MediaType.IMAGE ? optimize(media, "c_limit,w_1800") : null;
            return new Media(media.getId(), url, thumb, high, media.getType(), media.getMediaRole(), media.getAltText(),
                    media.getDisplayOrder(), media.isPrimary(), media.getMimeType(), media.getFileSize(),
                    certificateVisible ? media.getCertificateLab() : null,
                    certificateVisible ? media.getCertificateNumber() : null,
                    certificateVisible ? media.getDocumentReference() : null,
                    certificateVisible ? media.getVerificationUrl() : null,
                    adminView || media.isCertificatePublic());
        }
        private static String optimize(ProductMedia media, String transform) {
            String url = media.getUrl();
            if (media.getCloudinaryPublicId() == null || url == null) return url;
            int index = url.indexOf("/upload/");
            return index < 0 ? url : url.substring(0, index + 8) + transform + ",q_auto,f_auto/" + url.substring(index + 8);
        }
    }
    public record Variant(Long id, String sku, String optionName, String optionValue, BigDecimal price,
                          int stockQuantity, int reservedQuantity, int soldQuantity, int availableQuantity) {}
}
