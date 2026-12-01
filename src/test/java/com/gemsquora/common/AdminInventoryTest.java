package com.gemsquora.common;

import com.gemsquora.category.CategoryRepository;
import com.gemsquora.product.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AdminInventoryTest {
    private ProductRepository products;
    private InventoryAdjustmentRepository adjustments;
    private AdminCatalogController controller;
    private Product product;
    private Authentication admin;

    @BeforeEach void setUp() {
        products=mock(ProductRepository.class); adjustments=mock(InventoryAdjustmentRepository.class);
        product=new Product(); product.setStockQuantity(4);
        admin=new org.springframework.security.authentication.TestingAuthenticationToken("store-owner",null,"ROLE_ADMIN");
        ProductVariantRepository variants=mock(ProductVariantRepository.class);
        var reservationService=new com.gemsquora.product.InventoryReservationService(products,variants,mock(com.gemsquora.product.InventoryReservationRepository.class),adjustments);
        controller=new AdminCatalogController(new ProductService(products,mock(CategoryRepository.class)),products,mock(CategoryRepository.class),adjustments,variants,reservationService);
        when(products.findByIdForUpdate(7L)).thenReturn(Optional.of(product));
    }

    @Test void stockAdjustmentIsRecordedWithAdminActor() {
        var result=controller.adjust(7L,new AdminCatalogController.AdjustmentRequest(3,"Received shipment"),admin);
        assertEquals(7,product.getStockQuantity());
        assertEquals(7,result.quantity());
        verify(adjustments).save(argThat(a->a.getQuantityBefore()==4&&a.getQuantityAfter()==7&&a.getActor().equals("store-owner")));
    }

    @Test void stockAdjustmentCannotMakeQuantityNegative() {
        assertThrows(ResponseStatusException.class,()->controller.adjust(7L,new AdminCatalogController.AdjustmentRequest(-5,"Correction"),admin));
        assertEquals(4,product.getStockQuantity());
        verify(adjustments,never()).save(any());
    }

    @Test void uniqueGemstoneCannotBeAdjustedAboveOneUnit() {
        product.setStockQuantity(1);
        product.setUniqueItem(true);
        assertThrows(ResponseStatusException.class,()->controller.adjust(7L,new AdminCatalogController.AdjustmentRequest(1,"Duplicate stone"),admin));
        assertEquals(1,product.getStockQuantity());
        verify(adjustments,never()).save(any());
    }

    @Test void adjustmentCannotConsumeReservedStock() {
        product.setStockQuantity(4); product.setReservedQuantity(3);
        assertThrows(ResponseStatusException.class,()->controller.adjust(7L,new AdminCatalogController.AdjustmentRequest(-2,"Count correction"),admin));
        assertEquals(4,product.getStockQuantity());
        verify(adjustments,never()).save(any());
    }
}
