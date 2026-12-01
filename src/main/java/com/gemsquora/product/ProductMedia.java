package com.gemsquora.product;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "product_media")
public class ProductMedia {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "product_id") private Product product;
    @Column(nullable = false, length = 1000) private String url;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private MediaType type;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private MediaRole mediaRole = MediaRole.GALLERY;
    @Column(length = 255) private String altText;
    @Column(nullable = false) private int displayOrder = 0;
    @Column(length = 512) private String cloudinaryPublicId;
    @Column(length = 128) private String cloudinaryAssetId;
    @Column(length = 10) private String cloudinaryResourceType;
    @Column(length = 20) private String cloudinaryDeliveryType;
    @Column(length = 255) private String originalFilename;
    @Column(length = 120) private String mimeType;
    private Long fileSize;
    @Column(name = "is_primary", nullable = false) private boolean primary = false;
    @Column(length = 120) private String certificateLab;
    @Column(length = 120) private String certificateNumber;
    @Column(length = 255) private String documentReference;
    @Column(length = 1000) private String verificationUrl;
    @Column(nullable = false) private boolean certificatePublic = false;
    @Column(nullable = false) private Instant createdAt = Instant.now();

    protected ProductMedia() {}

    /** Local development upload retained for existing assets and Cloudinary-free testing. */
    public ProductMedia(Product product, String url, MediaType type, String altText, int displayOrder) {
        this.product = product; this.url = url; this.type = type; this.altText = altText; this.displayOrder = displayOrder;
        this.mediaRole = switch (type) { case IMAGE -> MediaRole.GALLERY; case VIDEO -> MediaRole.PRODUCT_DEMO; case CERTIFICATE -> MediaRole.CERTIFICATE; };
    }

    public ProductMedia(Product product, String url, MediaType type, MediaRole role, String altText, int order,
                        String publicId, String assetId, String resourceType, String deliveryType,
                        String originalFilename, String mimeType, long fileSize,
                        String lab, String certificateNumber, String documentReference,
                        String verificationUrl, boolean certificatePublic) {
        this(product, url, type, altText, order); this.mediaRole = role;
        this.cloudinaryPublicId = publicId; this.cloudinaryAssetId = assetId;
        this.cloudinaryResourceType = resourceType; this.cloudinaryDeliveryType = deliveryType;
        this.originalFilename = originalFilename; this.mimeType = mimeType; this.fileSize = fileSize;
        this.certificateLab = lab; this.certificateNumber = certificateNumber;
        this.documentReference = documentReference; this.verificationUrl = verificationUrl;
        this.certificatePublic = certificatePublic;
    }

    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public String getUrl() { return url; }
    public MediaType getType() { return type; }
    public MediaRole getMediaRole() { return mediaRole; }
    public String getAltText() { return altText; }
    public int getDisplayOrder() { return displayOrder; }
    public String getCloudinaryPublicId() { return cloudinaryPublicId; }
    public String getCloudinaryAssetId() { return cloudinaryAssetId; }
    public String getCloudinaryResourceType() { return cloudinaryResourceType; }
    public String getCloudinaryDeliveryType() { return cloudinaryDeliveryType; }
    public String getOriginalFilename() { return originalFilename; }
    public String getMimeType() { return mimeType; }
    public Long getFileSize() { return fileSize; }
    public boolean isPrimary() { return primary; }
    public String getCertificateLab() { return certificateLab; }
    public String getCertificateNumber() { return certificateNumber; }
    public String getDocumentReference() { return documentReference; }
    public String getVerificationUrl() { return verificationUrl; }
    public boolean isCertificatePublic() { return certificatePublic; }
    public Instant getCreatedAt() { return createdAt; }
    public void setPrimary(boolean primary) { this.primary = primary; }
    public void setDisplayOrder(int order) { this.displayOrder = order; }
    public void setMediaRole(MediaRole role) { this.mediaRole = role; }
}
