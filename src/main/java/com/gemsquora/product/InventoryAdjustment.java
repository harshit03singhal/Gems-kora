package com.gemsquora.product;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="inventory_adjustments")
public class InventoryAdjustment {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id") private Product product;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="variant_id") private ProductVariant variant;
 @Column(nullable=false) private int quantityBefore;
 @Column(nullable=false) private int quantityAfter;
 @Column(nullable=false) private int adjustment;
 @Column(nullable=false,length=500) private String reason;
 @Column(nullable=false,length=160) private String actor;
 @Column(nullable=false) private Instant createdAt=Instant.now();
 protected InventoryAdjustment() {}
 public InventoryAdjustment(Product p,int before,int after,String reason,String actor){this.product=p;this.quantityBefore=before;this.quantityAfter=after;this.adjustment=after-before;this.reason=reason;this.actor=actor;}
 public InventoryAdjustment(Product p,ProductVariant variant,int before,int after,String reason,String actor){this(p,before,after,reason,actor);this.variant=variant;}
 public Long getId(){return id;} public int getQuantityBefore(){return quantityBefore;} public int getQuantityAfter(){return quantityAfter;} public int getAdjustment(){return adjustment;} public String getReason(){return reason;} public String getActor(){return actor;} public Instant getCreatedAt(){return createdAt;}
 public Long getVariantId(){return variant==null?null:variant.getId();} public String getVariantSku(){return variant==null?null:variant.getSku();}
}
