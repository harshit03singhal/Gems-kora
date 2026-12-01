package com.gemsquora.category;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findAllByOrderBySortOrderAscNameAsc();
    List<Category> findAllByActiveTrueOrderBySortOrderAscNameAsc();
    boolean existsByParent_IdAndActiveTrue(Long parentId);
    java.util.Optional<Category> findByIdAndActiveTrue(Long id);
}
