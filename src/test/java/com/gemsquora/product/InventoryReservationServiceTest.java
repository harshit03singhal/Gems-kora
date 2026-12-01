package com.gemsquora.product;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import java.lang.reflect.Field;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class InventoryReservationServiceTest {
    private final ProductRepository products = mock(ProductRepository.class);
    private final ProductVariantRepository variants = mock(ProductVariantRepository.class);
    private final InventoryReservationRepository reservations = mock(InventoryReservationRepository.class);
    private final InventoryAdjustmentRepository adjustments = mock(InventoryAdjustmentRepository.class);
    private final InventoryReservationService service = new InventoryReservationService(products, variants, reservations, adjustments);

    @BeforeEach void entityManagerForUnitTests() throws Exception {
        Field field=InventoryReservationService.class.getDeclaredField("entityManager"); field.setAccessible(true);
        Object manager=java.lang.reflect.Proxy.newProxyInstance(jakarta.persistence.EntityManager.class.getClassLoader(),new Class[]{jakarta.persistence.EntityManager.class},(proxy,method,args)->null);
        field.set(service,manager);
    }

    private Product product(long id, int stock, boolean unique) throws Exception {
        Product p = new Product(); setId(p, id); p.setStockQuantity(stock); p.setUniqueItem(unique); p.setStatus(ProductStatus.ACTIVE);
        return p;
    }
    private void setId(Object entity, long id) throws Exception {
        Field field = entity.getClass().getDeclaredField("id"); field.setAccessible(true); field.set(entity, id);
    }
    private final java.util.concurrent.atomic.AtomicReference<InventoryReservation> saved = new java.util.concurrent.atomic.AtomicReference<>();
    private void stubReservationSave() { when(reservations.save(any())).thenAnswer(call -> { InventoryReservation r=call.getArgument(0); saved.set(r); return r; }); }

    @Test void uniqueGemstoneCanBeReservedOnlyOnce() throws Exception {
        Product p = product(7, 1, true); when(products.findByIdForUpdate(7L)).thenReturn(Optional.of(p)); stubReservationSave();
        when(reservations.findByIdempotencyKey("attempt-one")).thenAnswer(call -> Optional.ofNullable(saved.get()));
        var first = service.reserve(new InventoryReservationService.ReserveRequest(7L, null, 1, "attempt-one"));
        assertEquals("ACTIVE", first.status()); assertEquals(1, p.getReservedQuantity());
        assertEquals(first.id(),service.reserve(new InventoryReservationService.ReserveRequest(7L,null,1,"attempt-one")).id());
        assertEquals(1,p.getReservedQuantity());
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> service.reserve(new InventoryReservationService.ReserveRequest(7L, null, 1, "attempt-two")));
        assertEquals(1, p.getStockQuantity());
    }

    @Test void bulkReservationDeductsOnConfirmationAndConfirmationIsIdempotent() throws Exception {
        Product p = product(8, 50, false); when(products.findByIdForUpdate(8L)).thenReturn(Optional.of(p)); stubReservationSave();
        when(reservations.findById(any())).thenAnswer(call -> Optional.ofNullable(saved.get()));
        var held = service.reserve(new InventoryReservationService.ReserveRequest(8L, null, 3, "bulk-1"));
        assertEquals(3, p.getReservedQuantity());
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> service.reserve(new InventoryReservationService.ReserveRequest(8L, null, 48, "bulk-2")));
        service.confirm(held.id(), "admin"); service.confirm(held.id(), "admin");
        assertEquals(47, p.getStockQuantity()); assertEquals(0, p.getReservedQuantity()); assertEquals(3, p.getSoldQuantity());
        verify(adjustments, times(1)).save(any());
    }

    @Test void jewelleryVariantsKeepSeparateAvailableQuantities() throws Exception {
        Product p = product(9, 0, false); ProductVariant v1 = new ProductVariant(p,"RING-S","Size","6",java.math.BigDecimal.TEN,4); ProductVariant v2 = new ProductVariant(p,"RING-M","Size","7",java.math.BigDecimal.TEN,2);
        setId(v1,91); setId(v2,92); p.getVariants().add(v1); p.getVariants().add(v2);
        when(products.findByIdForUpdate(9L)).thenReturn(Optional.of(p)); when(variants.findByIdForUpdate(91L)).thenReturn(Optional.of(v1)); stubReservationSave();
        service.reserve(new InventoryReservationService.ReserveRequest(9L,91L,3,"size-six"));
        assertEquals(3,v1.getReservedQuantity()); assertEquals(2,v2.getStockQuantity()-v2.getReservedQuantity());
    }
}
