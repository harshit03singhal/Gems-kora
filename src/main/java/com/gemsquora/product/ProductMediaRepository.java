package com.gemsquora.product;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProductMediaRepository extends JpaRepository<ProductMedia, Long> {
    Optional<ProductMedia> findByIdAndProductId(Long id, Long productId);
    List<ProductMedia> findByUrlEndingWithAndType(String filename, MediaType type);
}
