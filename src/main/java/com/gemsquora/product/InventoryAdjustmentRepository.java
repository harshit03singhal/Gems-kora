package com.gemsquora.product;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface InventoryAdjustmentRepository extends JpaRepository<InventoryAdjustment,Long>{ @org.springframework.data.jpa.repository.EntityGraph(attributePaths="variant") List<InventoryAdjustment> findTop50ByProductIdOrderByCreatedAtDesc(Long productId); }
