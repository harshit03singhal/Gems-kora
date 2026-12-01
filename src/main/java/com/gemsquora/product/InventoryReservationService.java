package com.gemsquora.product;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.Instant;
import java.util.UUID;

@Service
public class InventoryReservationService {
    private static final long RESERVATION_MINUTES = 15;
    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final InventoryReservationRepository reservations;
    private final InventoryAdjustmentRepository adjustments;
    @PersistenceContext private EntityManager entityManager;

    public InventoryReservationService(ProductRepository products, ProductVariantRepository variants,
            InventoryReservationRepository reservations, InventoryAdjustmentRepository adjustments) {
        this.products = products; this.variants = variants; this.reservations = reservations; this.adjustments = adjustments;
    }

    @Transactional
    public ReservationResult reserve(ReserveRequest request) {
        Product product = products.findByIdForUpdate(request.productId()).orElseThrow(() -> notFound("Product not found"));
        InventoryReservation existing = reservations.findByIdempotencyKey(request.idempotencyKey()).orElse(null);
        if (existing != null) {
            if (!existing.getProduct().getId().equals(request.productId()) || !java.util.Objects.equals(existing.getVariant() == null ? null : existing.getVariant().getId(), request.variantId()) || existing.getQuantity() != request.quantity())
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key was already used for a different request");
            if (existing.getStatus() == InventoryReservation.Status.ACTIVE && !existing.getExpiresAt().isAfter(Instant.now())) expire(existing);
            return result(existing);
        }
        if (product.getStatus() != ProductStatus.ACTIVE) throw new ResponseStatusException(HttpStatus.CONFLICT, "Product is not available for purchase");
        ProductVariant variant = null;
        if (request.variantId() != null) {
            variant = variants.findByIdForUpdate(request.variantId()).orElseThrow(() -> notFound("Variant not found"));
            if (!variant.getProduct().getId().equals(product.getId())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Variant does not belong to product");
        } else if (!product.getVariants().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a product variant");
        }
        if (product.isUniqueItem() && (variant != null || request.quantity() != 1)) throw new ResponseStatusException(HttpStatus.CONFLICT, "A unique gemstone can only be reserved as one physical item");
        int stock = variant == null ? product.getStockQuantity() : variant.getStockQuantity();
        int reserved = variant == null ? product.getReservedQuantity() : variant.getReservedQuantity();
        if (product.isTrackInventory() && request.quantity() > stock - reserved) throw new ResponseStatusException(HttpStatus.CONFLICT, "Requested quantity exceeds available stock");
        if (product.isTrackInventory()) {
            if (variant == null) product.setReservedQuantity(reserved + request.quantity());
            else variant.setReservedQuantity(reserved + request.quantity());
        }
        InventoryReservation reservation = reservations.save(new InventoryReservation(request.idempotencyKey(), product, variant, request.quantity(), Instant.now().plusSeconds(RESERVATION_MINUTES * 60)));
        return result(reservation);
    }

    @Transactional
    public ReservationResult confirm(UUID id, String actor) {
        InventoryReservation reservation = reservations.findById(id).orElseThrow(() -> notFound("Reservation not found"));
        Product product = products.findByIdForUpdate(reservation.getProduct().getId()).orElseThrow(() -> notFound("Product not found"));
        entityManager.refresh(reservation);
        if (reservation.getStatus() == InventoryReservation.Status.CONFIRMED) return result(reservation);
        if (reservation.getStatus() != InventoryReservation.Status.ACTIVE) throw new ResponseStatusException(HttpStatus.CONFLICT, "Reservation is no longer active");
        if (!reservation.getExpiresAt().isAfter(Instant.now())) { expire(reservation); return result(reservation); }
        ProductVariant variant = reservation.getVariant() == null ? null : variants.findByIdForUpdate(reservation.getVariant().getId()).orElseThrow(() -> notFound("Variant not found"));
        if (product.isTrackInventory()) {
            int before = variant == null ? product.getStockQuantity() : variant.getStockQuantity();
            int reserved = variant == null ? product.getReservedQuantity() : variant.getReservedQuantity();
            if (reserved < reservation.getQuantity() || before < reservation.getQuantity()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Reserved stock is inconsistent");
            int after = before - reservation.getQuantity();
            if (variant == null) { product.setStockQuantity(after); product.setReservedQuantity(reserved - reservation.getQuantity()); product.setSoldQuantity(product.getSoldQuantity() + reservation.getQuantity()); }
            else { variant.setStockQuantity(after); variant.setReservedQuantity(reserved - reservation.getQuantity()); variant.setSoldQuantity(variant.getSoldQuantity() + reservation.getQuantity()); }
            adjustments.save(new InventoryAdjustment(product, variant, before, after, "Reservation " + id + " confirmed", actor));
        } else if (variant == null) product.setSoldQuantity(product.getSoldQuantity() + reservation.getQuantity());
        else variant.setSoldQuantity(variant.getSoldQuantity() + reservation.getQuantity());
        reservation.setStatus(InventoryReservation.Status.CONFIRMED); reservation.setCompletedAt(Instant.now());
        return result(reservation);
    }

    @Transactional
    public ReservationResult release(UUID id) {
        InventoryReservation reservation = reservations.findById(id).orElseThrow(() -> notFound("Reservation not found"));
        Product product = products.findByIdForUpdate(reservation.getProduct().getId()).orElseThrow(() -> notFound("Product not found"));
        entityManager.refresh(reservation);
        if (reservation.getStatus() == InventoryReservation.Status.ACTIVE) releaseCounts(reservation, product, InventoryReservation.Status.RELEASED);
        return result(reservation);
    }

    @Transactional
    public void expireDue() {
        for (InventoryReservation r : reservations.findTop100ByStatusAndExpiresAtBeforeOrderByExpiresAtAsc(InventoryReservation.Status.ACTIVE, Instant.now())) {
            Product p = products.findByIdForUpdate(r.getProduct().getId()).orElse(null);
            if (p != null) entityManager.refresh(r);
            if (p != null && r.getStatus() == InventoryReservation.Status.ACTIVE && !r.getExpiresAt().isAfter(Instant.now())) releaseCounts(r, p, InventoryReservation.Status.EXPIRED);
        }
    }

    private void expire(InventoryReservation r) {
        Product p = products.findByIdForUpdate(r.getProduct().getId()).orElseThrow(() -> notFound("Product not found"));
        releaseCounts(r, p, InventoryReservation.Status.EXPIRED);
    }
    private void releaseCounts(InventoryReservation r, Product p, InventoryReservation.Status status) {
        if (p.isTrackInventory()) {
            ProductVariant v = r.getVariant() == null ? null : variants.findByIdForUpdate(r.getVariant().getId()).orElseThrow(() -> notFound("Variant not found"));
            if (v == null) p.setReservedQuantity(Math.max(0, p.getReservedQuantity() - r.getQuantity()));
            else v.setReservedQuantity(Math.max(0, v.getReservedQuantity() - r.getQuantity()));
        }
        r.setStatus(status); r.setCompletedAt(Instant.now());
    }
    private ReservationResult result(InventoryReservation r) { return new ReservationResult(r.getId(), r.getStatus().name(), r.getQuantity(), r.getExpiresAt()); }
    private ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND, message); }
    public record ReserveRequest(@jakarta.validation.constraints.NotNull Long productId, Long variantId,
            @jakarta.validation.constraints.Min(1) @jakarta.validation.constraints.Max(1000) int quantity,
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max=100) String idempotencyKey) {}
    public record ReservationResult(UUID id, String status, int quantity, Instant expiresAt) {}
}
