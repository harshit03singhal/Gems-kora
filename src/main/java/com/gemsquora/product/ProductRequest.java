package com.gemsquora.product;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record ProductRequest(
 @NotBlank @Size(max=250) String name, @Size(max=180) String slug, String description,
 @NotNull ProductType productType, ProductStatus status,
 @NotNull @DecimalMin("0.00") BigDecimal price, @DecimalMin("0.00") BigDecimal compareAtPrice,
 String sku, Boolean uniqueItem, Boolean featured, String gemstoneSpecies, String variety,
 @DecimalMin("0.001") BigDecimal caratWeight, String shape, String color, String origin, String treatment,
 String certificationLab, String certificateNumber, String material, String jewelleryType, Long categoryId,
 @Min(0) Integer stockQuantity, Boolean trackInventory, @Min(0) Integer lowStockThreshold,
 String shortDescription, @Pattern(regexp="INR|USD|EUR|GBP|AED") String currency, String clarity, String cut, String dimensions) {}
