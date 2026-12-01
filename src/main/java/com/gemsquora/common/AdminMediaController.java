package com.gemsquora.common;

import com.gemsquora.product.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.time.Duration;
import java.util.*;

@RestController
@Validated
public class AdminMediaController {
    private final ProductRepository products;
    private final ProductMediaRepository mediaRepository;
    private final ProductService productService;
    private final LocalMediaStorage storage;
    private final CloudinaryMediaService cloudinary;
    private final String configuredPublicBase;

    public AdminMediaController(ProductRepository products, ProductMediaRepository mediaRepository, ProductService productService,
                                LocalMediaStorage storage, CloudinaryMediaService cloudinary,
                                @Value("${app.media.public-base-url:}") String configuredPublicBase) {
        this.products = products; this.mediaRepository = mediaRepository; this.productService = productService;
        this.storage = storage; this.cloudinary = cloudinary; this.configuredPublicBase = configuredPublicBase;
    }

    @GetMapping("/api/admin/media/config") public Map<String, Object> config() { return cloudinary.configuration(); }

    @PostMapping("/api/admin/products/{productId}/media/signature")
    public CloudinaryMediaService.UploadSignature signature(@PathVariable Long productId,
            @Valid @RequestBody CloudinaryMediaService.SignatureRequest request) {
        if (!products.existsById(productId)) throw notFound("Product not found.");
        return cloudinary.sign(productId, request);
    }

    @PostMapping("/api/admin/products/{productId}/media/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ProductResponse register(@PathVariable Long productId, @Valid @RequestBody RegisterRequest request) {
        Product product = products.findById(productId).orElseThrow(() -> notFound("Product not found."));
        if (request.displayOrder() < 0) throw badRequest("Display order must be zero or greater.");
        CloudinaryMediaService.SignatureRequest data = request.metadata();
        CloudinaryMediaService.VerifiedAsset asset = cloudinary.verify(productId, data, request.publicId());
        String alt = StringUtils.hasText(data.altText()) ? data.altText().trim() : data.originalFilename().trim();
        ProductMedia media = new ProductMedia(product, asset.secureUrl(), data.type(), data.role(), alt,
                request.displayOrder(), asset.publicId(), asset.assetId(), asset.resourceType(), asset.deliveryType(),
                cleanFilename(data.originalFilename()), asset.mimeType(), asset.bytes(), clean(data.certificateLab()),
                clean(data.certificateNumber()), clean(data.documentReference()), clean(data.verificationUrl()),
                data.certificatePublic());
        product.addMedia(media);
        products.saveAndFlush(product);
        if (data.primary()) {
            product.getMedia().stream().filter(m -> m != media && m.isPrimary()).forEach(m -> m.setPrimary(false));
            products.flush();
            product.setPrimaryMedia(media);
        }
        products.flush();
        return productService.adminProduct(productId);
    }

    /** Local storage remains available when Cloudinary has not yet been configured. */
    @PostMapping(value = "/api/admin/products/{productId}/media/upload", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ProductResponse uploadLocal(@PathVariable Long productId, @RequestParam("file") MultipartFile file,
            @RequestParam MediaType type, @RequestParam(required = false) @Size(max = 255) String altText,
            @RequestParam(defaultValue = "0") int displayOrder, @RequestParam(required = false) MediaRole role,
            @RequestParam(defaultValue = "false") boolean primary, @RequestParam(required = false) String certificateLab,
            @RequestParam(required = false) String certificateNumber, @RequestParam(required = false) String documentReference,
            @RequestParam(required = false) String verificationUrl, @RequestParam(defaultValue = "false") boolean certificatePublic,
            HttpServletRequest request) {
        if (displayOrder < 0) throw badRequest("Display order must be zero or greater.");
        Product product = products.findById(productId).orElseThrow(() -> notFound("Product not found."));
        MediaRole actualRole = role == null ? switch (type) { case IMAGE -> MediaRole.GALLERY; case VIDEO -> MediaRole.PRODUCT_DEMO; case CERTIFICATE -> MediaRole.CERTIFICATE; } : role;
        validateRole(type, actualRole);
        if (primary && type != MediaType.IMAGE) throw badRequest("Only an image can be selected as the primary image.");
        if (certificatePublic && type != MediaType.CERTIFICATE) throw badRequest("Public certificate details apply only to certificates.");
        if ((certificateLab != null && certificateLab.length() > 120) || (certificateNumber != null && certificateNumber.length() > 120)
                || (documentReference != null && documentReference.length() > 255)) throw badRequest("Certificate fields exceed their maximum length.");
        if (verificationUrl != null && !verificationUrl.isBlank() && !verificationUrl.matches("https://[^\\s]+")) throw badRequest("Verification links must use HTTPS.");
        String filename = storage.store(file, type);
        try {
            String url = storage.publicUrl(filename, configuredPublicBase, request);
            String label = StringUtils.hasText(altText) ? altText.trim() : StringUtils.cleanPath(file.getOriginalFilename() == null ? "media" : file.getOriginalFilename());
            if (label.length() > 255) label = label.substring(0, 255);
            ProductMedia media = new ProductMedia(product, url, type, actualRole, label, displayOrder,
                    null, null, null, null, cleanFilename(file.getOriginalFilename()), file.getContentType(), file.getSize(),
                    clean(certificateLab), clean(certificateNumber), clean(documentReference), clean(verificationUrl), certificatePublic);
            product.addMedia(media);
            products.saveAndFlush(product);
            if (primary) { product.getMedia().stream().filter(m -> m != media && m.isPrimary()).forEach(m -> m.setPrimary(false)); products.flush(); product.setPrimaryMedia(media); }
            products.flush();
            return productService.adminProduct(productId);
        } catch (RuntimeException e) { storage.delete(filename); throw e; }
    }

    @PutMapping("/api/admin/products/{productId}/media/order")
    @Transactional
    public ProductResponse reorder(@PathVariable Long productId, @Valid @RequestBody ReorderRequest request) {
        Product product = products.findById(productId).orElseThrow(() -> notFound("Product not found."));
        List<ProductMedia> items = product.getMedia();
        List<Long> ids = request.mediaIds();
        if (ids.size() != items.size() || new HashSet<>(ids).size() != ids.size()
                || !items.stream().map(ProductMedia::getId).collect(java.util.stream.Collectors.toSet()).equals(new HashSet<>(ids)))
            throw badRequest("The media order must list every attached media item exactly once.");
        Map<Long, ProductMedia> byId = new HashMap<>(); items.forEach(item -> byId.put(item.getId(), item));
        for (int order = 0; order < ids.size(); order++) byId.get(ids.get(order)).setDisplayOrder(order);
        return productService.adminProduct(productId);
    }

    @PutMapping("/api/admin/products/{productId}/media/{mediaId}/primary")
    @Transactional
    public ProductResponse primary(@PathVariable Long productId, @PathVariable Long mediaId) {
        Product product = products.findById(productId).orElseThrow(() -> notFound("Product not found."));
        ProductMedia media = product.getMedia().stream().filter(item -> Objects.equals(item.getId(), mediaId)).findFirst().orElseThrow(() -> notFound("Media item not found."));
        if (media.getType() != MediaType.IMAGE) throw badRequest("Only a product image can be selected as the primary image.");
        product.getMedia().stream().filter(item -> item.isPrimary()).forEach(item -> item.setPrimary(false));
        products.flush();
        product.setPrimaryMedia(media);
        products.flush();
        return productService.adminProduct(productId);
    }

    @DeleteMapping("/api/admin/products/{productId}/media/item/{mediaId}")
    @Transactional
    public ProductResponse removeById(@PathVariable Long productId, @PathVariable Long mediaId) {
        Product product = products.findById(productId).orElseThrow(() -> notFound("Product not found."));
        ProductMedia media = product.getMedia().stream().filter(item -> Objects.equals(item.getId(), mediaId)).findFirst().orElseThrow(() -> notFound("Media item not found."));
        boolean wasPrimary = media.isPrimary();
        cloudinary.delete(media);
        if (media.getCloudinaryPublicId() == null) storage.deleteIfManagedUrl(media.getUrl());
        product.removeMedia(media);
        products.flush();
        if (wasPrimary) product.getMedia().stream().filter(item -> item.getType() == MediaType.IMAGE)
                .min(Comparator.comparingInt(ProductMedia::getDisplayOrder)).ifPresent(product::setPrimaryMedia);
        products.flush();
        return productService.adminProduct(productId);
    }

    /** Legacy index delete kept for existing clients. */
    @DeleteMapping("/api/admin/products/{productId}/media/{index}")
    @Transactional
    public ProductResponse removeLegacy(@PathVariable Long productId, @PathVariable int index) {
        Product product = products.findById(productId).orElseThrow(() -> notFound("Product not found."));
        List<ProductMedia> ordered = product.getMedia().stream().sorted(Comparator.comparingInt(ProductMedia::getDisplayOrder)).toList();
        if (index < 0 || index >= ordered.size()) throw notFound("Media item not found.");
        return removeById(productId, ordered.get(index).getId());
    }

    @GetMapping("/api/admin/products/{productId}/media/{mediaId}/access")
    public Map<String, String> privateAccess(@PathVariable Long productId, @PathVariable Long mediaId) {
        ProductMedia media = mediaRepository.findByIdAndProductId(mediaId, productId).orElseThrow(() -> notFound("Media item not found."));
        if (media.getType() != MediaType.CERTIFICATE) throw notFound("Certificate not found.");
        String url = media.getCloudinaryPublicId() == null ? media.getUrl() : cloudinary.privateDownload(media);
        return Map.of("url", url);
    }

    @GetMapping("/api/media/{filename:.+}")
    public ResponseEntity<Resource> get(@PathVariable String filename, Authentication authentication) {
        if (!mediaRepository.findByUrlEndingWithAndType(filename, MediaType.CERTIFICATE).isEmpty()
                && (authentication == null || authentication.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Certificate documents require admin authorization.");
        var path = storage.resolve(filename);
        if (!Files.isRegularFile(path) || !Files.isReadable(path)) throw notFound("Media file not found.");
        return ResponseEntity.ok().contentType(org.springframework.http.MediaType.parseMediaType(storage.contentType(filename)))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePrivate().mustRevalidate())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .header("X-Content-Type-Options", "nosniff").body(new FileSystemResource(path));
    }

    private void validateRole(MediaType type, MediaRole role) {
        boolean valid = switch (type) {
            case IMAGE -> EnumSet.of(MediaRole.PRIMARY_IMAGE, MediaRole.GALLERY, MediaRole.FRONT_VIEW, MediaRole.SIDE_VIEW, MediaRole.MACRO).contains(role);
            case VIDEO -> EnumSet.of(MediaRole.PRODUCT_DEMO, MediaRole.GEMSTONE_ROTATION, MediaRole.JEWELLERY_DEMO).contains(role);
            case CERTIFICATE -> role == MediaRole.CERTIFICATE;
        };
        if (!valid) throw badRequest("Media role does not match the selected media type.");
    }
    private String cleanFilename(String filename) { return filename == null ? "media" : StringUtils.cleanPath(filename).substring(Math.max(0, StringUtils.cleanPath(filename).length() - 255)); }
    private String clean(String text) { return StringUtils.hasText(text) ? text.trim() : null; }
    private ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND, message); }
    private ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }

    public record RegisterRequest(@NotBlank String publicId, @NotNull @Valid CloudinaryMediaService.SignatureRequest metadata, @Min(0) int displayOrder) {}
    public record ReorderRequest(@NotNull List<@NotNull Long> mediaIds) {}
}
