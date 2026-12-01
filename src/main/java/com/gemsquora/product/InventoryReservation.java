package com.gemsquora.product;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inventory_reservations")
public class InventoryReservation {
    @Id private UUID id;
    @Column(nullable = false, unique = true, length = 100) private String idempotencyKey;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "product_id") private Product product;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "variant_id") private ProductVariant variant;
    @Column(nullable = false) private int quantity;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Status status;
    @Column(nullable = false) private Instant createdAt = Instant.now();
    @Column(nullable = false) private Instant expiresAt;
    private Instant completedAt;

    protected InventoryReservation() {}
    public InventoryReservation(String key, Product product, ProductVariant variant, int quantity, Instant expiresAt) {
        this.id = UUID.randomUUID(); this.idempotencyKey = key; this.product = product;
        this.variant = variant; this.quantity = quantity; this.expiresAt = expiresAt; this.status = Status.ACTIVE;
    }
    public enum Status { ACTIVE, CONFIRMED, RELEASED, EXPIRED }
    public UUID getId() { return id; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Product getProduct() { return product; }
    public ProductVariant getVariant() { return variant; }
    public int getQuantity() { return quantity; }
    public Status getStatus() { return status; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setStatus(Status status) { this.status = status; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
}
