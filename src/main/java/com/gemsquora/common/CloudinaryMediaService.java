package com.gemsquora.common;

import com.gemsquora.product.MediaRole;
import com.gemsquora.product.MediaType;
import com.gemsquora.product.Product;
import com.gemsquora.product.ProductMedia;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.*;

@Service
public class CloudinaryMediaService {
    public static final long MAX_UPLOAD_BYTES = 20L * 1024 * 1024;
    private final String cloudName;
    private final String apiKey;
    private final String apiSecret;
    private final CloudinaryMediaOperations operations;

    public CloudinaryMediaService(@Value("${app.cloudinary.cloud-name:}") String cloudName,
                                  @Value("${app.cloudinary.api-key:}") String apiKey,
                                  @Value("${app.cloudinary.api-secret:}") String apiSecret,
                                  CloudinaryMediaOperations operations) {
        this.cloudName = clean(cloudName); this.apiKey = clean(apiKey); this.apiSecret = clean(apiSecret);
        this.operations = operations;
    }

    public boolean configured() { return cloudName != null && apiKey != null && apiSecret != null; }
    public Map<String, Object> configuration() {
        return Map.of("provider", configured() ? "CLOUDINARY" : "LOCAL", "cloudinaryConfigured", configured(), "maxFileSize", MAX_UPLOAD_BYTES);
    }

    public UploadSignature sign(Long productId, SignatureRequest request) {
        ensureConfigured(); validate(productId, request);
        String resourceType = request.type() == MediaType.VIDEO ? "video" : "image";
        String deliveryType = request.type() == MediaType.CERTIFICATE ? "authenticated" : "upload";
        String publicId = "gems-quora/products/" + productId + "/" + UUID.randomUUID();
        long timestamp = Instant.now().getEpochSecond();
        List<String> formats = formatsFor(request.type());
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("timestamp", timestamp); params.put("public_id", publicId);
        params.put("type", deliveryType); params.put("overwrite", false);
        params.put("allowed_formats", String.join(",", formats));
        Map<?, ?> signed;
        try { signed = operations.sign(params); }
        catch (Exception e) { throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Cloudinary could not create an upload signature."); }
        return new UploadSignature(cloudName, Objects.toString(signed.get("api_key"), apiKey), Objects.toString(signed.get("signature"), ""),
                timestamp, publicId, resourceType, deliveryType, formats, MAX_UPLOAD_BYTES);
    }

    public VerifiedAsset verify(Long productId, SignatureRequest request, String publicId) {
        ensureConfigured(); validate(productId, request);
        String prefix = "gems-quora/products/" + productId + "/";
        if (publicId == null || !publicId.startsWith(prefix) || publicId.length() > prefix.length() + 40 || publicId.contains(".."))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Upload reference is invalid for this product.");
        String resourceType = request.type() == MediaType.VIDEO ? "video" : "image";
        String deliveryType = request.type() == MediaType.CERTIFICATE ? "authenticated" : "upload";
        try {
            Map<?, ?> asset = operations.resource(publicId, resourceType, deliveryType);
            String returnedId = Objects.toString(asset.get("public_id"), "");
            String returnedResource = Objects.toString(asset.get("resource_type"), "");
            String returnedDelivery = Objects.toString(asset.get("type"), "");
            String format = Objects.toString(asset.get("format"), "").toLowerCase(Locale.ROOT);
            long bytes = Long.parseLong(Objects.toString(asset.get("bytes"), "-1"));
            String secureUrl = Objects.toString(asset.get("secure_url"), "");
            String assetId = Objects.toString(asset.get("asset_id"), "");
            String mime = mimeFor(format);
            if (!returnedId.equals(publicId) || !returnedResource.equals(resourceType) || !returnedDelivery.equals(deliveryType)
                    || bytes <= 0 || bytes > MAX_UPLOAD_BYTES || !formatsFor(request.type()).contains(format)
                    || !allowedMime(request.type()).contains(request.mimeType().toLowerCase(Locale.ROOT))
                    || !secureUrl.startsWith("https://") || assetId.isBlank()) {
                destroy(publicId, resourceType, deliveryType);
                throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Uploaded file failed media type or size validation.");
            }
            return new VerifiedAsset(publicId, assetId, resourceType, deliveryType, secureUrl, format, mime, bytes);
        } catch (ResponseStatusException e) { throw e; }
        catch (Exception e) { throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Cloudinary could not verify the uploaded asset."); }
    }

    public void delete(ProductMedia media) {
        if (media.getCloudinaryPublicId() == null) return;
        ensureConfigured(); destroy(media.getCloudinaryPublicId(), media.getCloudinaryResourceType(), media.getCloudinaryDeliveryType());
    }

    public String privateDownload(ProductMedia media) {
        ensureConfigured();
        if (media.getType() != MediaType.CERTIFICATE || media.getCloudinaryPublicId() == null)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Private certificate file not found.");
        try {
            return operations.privateDownload(media.getCloudinaryPublicId(), "pdf", media.getCloudinaryResourceType(), media.getCloudinaryDeliveryType(), Instant.now().plusSeconds(300).getEpochSecond());
        } catch (Exception e) { throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not create a secure certificate link."); }
    }

    public String optimizedImageUrl(ProductMedia media, int width, int height, boolean crop) {
        String url = media.getUrl();
        if (media.getCloudinaryPublicId() == null || media.getType() != MediaType.IMAGE || url == null) return url;
        int upload = url.indexOf("/upload/");
        if (upload < 0) return url;
        String transform = crop ? "c_fill,w_" + width + ",h_" + height : "c_limit,w_" + width;
        return url.substring(0, upload + 8) + transform + ",q_auto,f_auto/" + url.substring(upload + 8);
    }

    private void destroy(String publicId, String resourceType, String deliveryType) {
        try {
            Map<?, ?> result = operations.destroy(publicId, resourceType, deliveryType);
            if (!"ok".equals(Objects.toString(result.get("result"), "")) && !"not found".equals(Objects.toString(result.get("result"), "")))
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Cloudinary could not delete the asset.");
        } catch (ResponseStatusException e) { throw e; }
        catch (Exception e) { throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Cloudinary could not delete the asset."); }
    }

    private void validate(Long productId, SignatureRequest request) {
        if (productId == null || productId < 1 || request == null || request.type() == null || request.role() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A product, media type and media role are required.");
        if (request.fileSize() < 1 || request.fileSize() > MAX_UPLOAD_BYTES)
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Files must be between 1 byte and 20 MB.");
        if (request.originalFilename() == null || request.originalFilename().isBlank() || request.originalFilename().length() > 255)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Original filename is required and must be at most 255 characters.");
        if (request.mimeType() == null || !allowedMime(request.type()).contains(request.mimeType().toLowerCase(Locale.ROOT)))
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "File MIME type is not supported for this media type.");
        boolean roleMatches = switch (request.type()) {
            case IMAGE -> EnumSet.of(MediaRole.PRIMARY_IMAGE, MediaRole.GALLERY, MediaRole.FRONT_VIEW, MediaRole.SIDE_VIEW, MediaRole.MACRO).contains(request.role());
            case VIDEO -> EnumSet.of(MediaRole.PRODUCT_DEMO, MediaRole.GEMSTONE_ROTATION, MediaRole.JEWELLERY_DEMO).contains(request.role());
            case CERTIFICATE -> request.role() == MediaRole.CERTIFICATE;
        };
        if (!roleMatches) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Media role does not match the selected media type.");
        if (request.altText() != null && request.altText().length() > 255) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Alt text must be at most 255 characters.");
        if (tooLong(request.certificateLab(), 120) || tooLong(request.certificateNumber(), 120) || tooLong(request.documentReference(), 255))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Certificate fields exceed their maximum length.");
        if (request.primary() && request.type() != MediaType.IMAGE)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only an image can be selected as the primary image.");
        if (request.certificatePublic() && request.type() != MediaType.CERTIFICATE)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Public certificate details apply only to certificate documents.");
        if (request.verificationUrl() != null && !request.verificationUrl().isBlank()
                && !request.verificationUrl().matches("https://[^\\s]+")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Verification links must use HTTPS.");
    }

    private List<String> allowedMime(MediaType type) { return switch (type) {
        case IMAGE -> List.of("image/jpeg", "image/png", "image/webp", "image/gif");
        case VIDEO -> List.of("video/mp4", "video/webm", "video/quicktime");
        case CERTIFICATE -> List.of("application/pdf");
    }; }
    private List<String> formatsFor(MediaType type) { return switch (type) {
        case IMAGE -> List.of("jpg", "jpeg", "png", "webp", "gif");
        case VIDEO -> List.of("mp4", "webm", "mov");
        case CERTIFICATE -> List.of("pdf");
    }; }
    private String mimeFor(String format) { return switch (format) {
        case "jpg", "jpeg" -> "image/jpeg"; case "png" -> "image/png"; case "webp" -> "image/webp"; case "gif" -> "image/gif";
        case "mp4" -> "video/mp4"; case "webm" -> "video/webm"; case "mov" -> "video/quicktime"; case "pdf" -> "application/pdf";
        default -> "application/octet-stream";
    }; }
    private void ensureConfigured() { if (!configured()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Cloudinary is not configured. Set CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY and CLOUDINARY_API_SECRET."); }
    private static String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private boolean tooLong(String value, int max) { return value != null && value.length() > max; }

    public record SignatureRequest(MediaType type, MediaRole role, String mimeType, long fileSize, String originalFilename,
                                   String altText, String certificateLab, String certificateNumber, String documentReference,
                                   String verificationUrl, boolean certificatePublic, boolean primary) {}
    public record UploadSignature(String cloudName, String apiKey, String signature, long timestamp, String publicId,
                                  String resourceType, String deliveryType, List<String> allowedFormats, long maxFileSize) {}
    public record VerifiedAsset(String publicId, String assetId, String resourceType, String deliveryType, String secureUrl,
                                String format, String mimeType, long bytes) {}
}
