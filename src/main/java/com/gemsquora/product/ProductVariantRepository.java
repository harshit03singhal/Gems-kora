package com.gemsquora.product;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface ProductVariantRepository extends JpaRepository<ProductVariant,Long>{
 @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
 @org.springframework.data.jpa.repository.Query("select v from ProductVariant v join fetch v.product where v.id=:id")
 Optional<ProductVariant> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") Long id);
}
