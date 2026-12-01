package com.gemsquora.product;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import com.gemsquora.category.CategoryRepository;
import jakarta.persistence.criteria.JoinType;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;
@Service
public class ProductService {
 private final ProductRepository repository;
 private final CategoryRepository categories;
 public ProductService(ProductRepository repository, CategoryRepository categories){this.repository=repository;this.categories=categories;}
 @Transactional(readOnly=true)
 public Page<ProductResponse> findAll(String q, String category, ProductType type, BigDecimal minPrice,
        BigDecimal maxPrice, String shape, String color, String variety, Boolean featured,
        int page, int size, String sort, String direction) {
  if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0)
   throw new IllegalArgumentException("minPrice must be less than or equal to maxPrice");
  String property = switch (sort == null ? "createdAt" : sort) {
  case "price" -> "price"; case "name" -> "name"; case "createdAt" -> "createdAt"; case "featured" -> "featured"; default -> throw new IllegalArgumentException("sort must be price, name, createdAt, or featured");
  };
  Sort.Direction order = "asc".equalsIgnoreCase(direction) ? Sort.Direction.ASC : Sort.Direction.DESC;
  Sort sorting = property.equals("featured") ? Sort.by(Sort.Direction.DESC,"featured").and(Sort.by(Sort.Direction.DESC,"createdAt")) : Sort.by(order,property);
  Pageable pageable = PageRequest.of(Math.max(0,page), Math.max(1,Math.min(size,100)), sorting);
  Specification<Product> spec = (root, query, cb) -> cb.equal(root.get("status"), ProductStatus.ACTIVE);
  if (q != null && !q.isBlank()) {
   String pattern = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
   spec = spec.and((root, query, cb) -> cb.or(cb.like(cb.lower(root.get("name")),pattern),
     cb.like(cb.lower(root.get("description")),pattern), cb.like(cb.lower(root.get("sku")),pattern),
     cb.like(cb.lower(root.get("gemstoneSpecies")),pattern), cb.like(cb.lower(root.get("variety")),pattern),
     cb.like(cb.lower(root.get("color")),pattern), cb.like(cb.lower(root.get("shape")),pattern),
     cb.like(cb.lower(root.get("jewelleryType")),pattern)));
  }
  if (category != null && !category.isBlank()) spec = spec.and((root,query,cb) -> {
   var c = root.join("category", JoinType.LEFT);
   var parent = c.join("parent", JoinType.LEFT);
   return cb.or(cb.equal(c.get("slug"), category), cb.equal(parent.get("slug"), category));
  });
  if (type != null) spec=spec.and((root,query,cb)->cb.equal(root.get("productType"),type));
  if (minPrice != null) spec=spec.and((root,query,cb)->cb.greaterThanOrEqualTo(root.get("price"),minPrice));
  if (maxPrice != null) spec=spec.and((root,query,cb)->cb.lessThanOrEqualTo(root.get("price"),maxPrice));
  if (shape != null && !shape.isBlank()) spec=spec.and((root,query,cb)->cb.equal(cb.lower(root.get("shape")),shape.toLowerCase(Locale.ROOT)));
  if (color != null && !color.isBlank()) spec=spec.and((root,query,cb)->cb.equal(cb.lower(root.get("color")),color.toLowerCase(Locale.ROOT)));
  if (variety != null && !variety.isBlank()) spec=spec.and((root,query,cb)->cb.equal(cb.lower(root.get("variety")),variety.toLowerCase(Locale.ROOT)));
  if (Boolean.TRUE.equals(featured)) spec=spec.and((root,query,cb)->cb.isTrue(root.get("featured")));
  return repository.findAll(spec,pageable).map(ProductResponse::from);
 }
 @Transactional(readOnly=true) public ProductResponse findById(Long id){return ProductResponse.from(entityById(id));}
 @Transactional(readOnly=true) public ProductResponse findBySlug(String slug){return ProductResponse.from(repository.findBySlugAndStatus(slug,ProductStatus.ACTIVE).orElseThrow(()->new ProductNotFoundException(slug)));}
 private Product entityById(Long id){return repository.findByIdAndStatus(id,ProductStatus.ACTIVE).orElseThrow(()->new ProductNotFoundException(id));}
 @Transactional public ProductResponse create(ProductRequest r){Product p=new Product();apply(p,r,true);return ProductResponse.from(repository.save(p));}
 @Transactional public ProductResponse update(Long id,ProductRequest r){Product p=repository.findById(id).orElseThrow(()->new ProductNotFoundException(id));apply(p,r,false);return ProductResponse.from(repository.save(p));}
 @Transactional public void delete(Long id){repository.delete(repository.findById(id).orElseThrow(()->new ProductNotFoundException(id)));}
 private void apply(Product p,ProductRequest r,boolean creating){p.setName(r.name());p.setSlug(r.slug()==null||r.slug().isBlank()?slug(r.name()):r.slug());p.setDescription(r.description());p.setShortDescription(r.shortDescription());p.setCurrency(r.currency()==null?"INR":r.currency());p.setProductType(r.productType());p.setStatus(r.status()==null?ProductStatus.DRAFT:r.status());p.setPrice(r.price());p.setCompareAtPrice(r.compareAtPrice());p.setSku(r.sku());p.setUniqueItem(Boolean.TRUE.equals(r.uniqueItem()));p.setFeatured(Boolean.TRUE.equals(r.featured()));if(creating)p.setStockQuantity(r.stockQuantity()==null?(p.isUniqueItem()?1:0):r.stockQuantity());if(p.isUniqueItem()&&p.getStockQuantity()>1)throw new IllegalArgumentException("A unique physical item can have at most one unit in stock");p.setTrackInventory(p.isUniqueItem()||r.trackInventory()==null||r.trackInventory());p.setLowStockThreshold(r.lowStockThreshold()==null?2:r.lowStockThreshold());p.setGemstoneSpecies(r.gemstoneSpecies());p.setVariety(r.variety());p.setCaratWeight(r.caratWeight());p.setShape(r.shape());p.setClarity(r.clarity());p.setCut(r.cut());p.setDimensions(r.dimensions());p.setColor(r.color());p.setOrigin(r.origin());p.setTreatment(r.treatment());p.setCertificationLab(r.certificationLab());p.setCertificateNumber(r.certificateNumber());p.setMaterial(r.material());p.setJewelleryType(r.jewelleryType());p.setCategory(r.categoryId()==null?null:categories.findByIdAndActiveTrue(r.categoryId()).orElseThrow(()->new IllegalArgumentException("Unknown or inactive category id: "+r.categoryId())));}
 @Transactional(readOnly=true) public Page<ProductResponse> adminList(String q, ProductStatus status, ProductType type, Long categoryId, int page, int size, String sort, String direction) {
  Specification<Product> spec=(root,query,cb)->cb.conjunction();
  if(status!=null) spec=spec.and((root,query,cb)->cb.equal(root.get("status"),status));
  if(type!=null) spec=spec.and((root,query,cb)->cb.equal(root.get("productType"),type));
  if(categoryId!=null) spec=spec.and((root,query,cb)->cb.equal(root.get("category").get("id"),categoryId));
  if(q!=null&&!q.isBlank()) { String pattern="%"+q.trim().toLowerCase(Locale.ROOT)+"%"; spec=spec.and((root,query,cb)->cb.or(cb.like(cb.lower(root.get("name")),pattern),cb.like(cb.lower(root.get("sku")),pattern))); }
  String property=switch(sort==null?"updatedAt":sort){case "name"->"name";case "price"->"price";case "updatedAt"->"updatedAt";default->throw new IllegalArgumentException("sort must be name, price, or updatedAt");};
  Sort.Direction order="asc".equalsIgnoreCase(direction)?Sort.Direction.ASC:Sort.Direction.DESC;
  return repository.findAll(spec,PageRequest.of(Math.max(0,page),Math.max(1,Math.min(size,100)),Sort.by(order,property))).map(ProductResponse::from);
 }
 @Transactional(readOnly=true) public ProductResponse adminProduct(Long id) { return ProductResponse.from(repository.findById(id).orElseThrow(()->new ProductNotFoundException(id)),true); }
 @Transactional public void archive(Long id) { Product p=repository.findById(id).orElseThrow(()->new ProductNotFoundException(id)); p.setStatus(ProductStatus.DRAFT); }
 private String slug(String n){return n.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+","-").replaceAll("(^-|-$)","")+"-"+UUID.randomUUID().toString().substring(0,8);}
}
