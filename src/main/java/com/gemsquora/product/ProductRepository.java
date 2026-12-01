package com.gemsquora.product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.Optional;
public interface ProductRepository extends JpaRepository<Product,Long>, JpaSpecificationExecutor<Product> {
 @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
 @org.springframework.data.jpa.repository.Query("select p from Product p where p.id = :id")
 Optional<Product> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") Long id);
 Optional<Product> findBySlug(String slug);
 Optional<Product> findBySlugAndStatus(String slug, ProductStatus status);
 Optional<Product> findByIdAndStatus(Long id, ProductStatus status);
 long countByStatus(ProductStatus status);
 @org.springframework.data.jpa.repository.Query("select count(distinct p) from Product p where p.trackInventory = true and ((not exists (select v.id from ProductVariant v where v.product=p) and p.stockQuantity > p.reservedQuantity and p.stockQuantity - p.reservedQuantity <= p.lowStockThreshold) or exists (select v.id from ProductVariant v where v.product=p and v.stockQuantity > v.reservedQuantity and v.stockQuantity-v.reservedQuantity <= p.lowStockThreshold))") long countLowStock();
 @org.springframework.data.jpa.repository.Query("select count(distinct p) from Product p where p.trackInventory = true and ((not exists (select v.id from ProductVariant v where v.product=p) and p.stockQuantity <= p.reservedQuantity) or (exists (select v.id from ProductVariant v where v.product=p) and not exists (select v.id from ProductVariant v where v.product=p and v.stockQuantity > v.reservedQuantity)))") long countOutOfStock();
}
