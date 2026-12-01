package com.gemsquora.product;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity @Table(name="product_variants")
public class ProductVariant {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id") private Product product;
 @Column(nullable=false,length=100) private String sku;
 @Column(length=120) private String optionName;
 @Column(length=120) private String optionValue;
 @Column(nullable=false,precision=12,scale=2) private BigDecimal price;
 @Column(nullable=false) private int stockQuantity;
 @Column(nullable=false) private int reservedQuantity=0;
 @Column(nullable=false) private int soldQuantity=0;
 public ProductVariant(){} public ProductVariant(Product p,String sku,String name,String value,BigDecimal price,int stock){this.product=p;this.sku=sku;this.optionName=name;this.optionValue=value;this.price=price;this.stockQuantity=stock;this.reservedQuantity=0;} public Long getId(){return id;} public Product getProduct(){return product;} public String getSku(){return sku;} public String getOptionName(){return optionName;} public String getOptionValue(){return optionValue;} public BigDecimal getPrice(){return price;} public int getStockQuantity(){return stockQuantity;} public int getReservedQuantity(){return reservedQuantity;}
 public void setStockQuantity(int stockQuantity){this.stockQuantity=stockQuantity;} public void setReservedQuantity(int value){reservedQuantity=value;} public int getSoldQuantity(){return soldQuantity;} public void setSoldQuantity(int value){soldQuantity=value;}
 public void setSku(String sku){this.sku=sku;} public void setOptionName(String name){this.optionName=name;} public void setOptionValue(String value){this.optionValue=value;} public void setPrice(BigDecimal price){this.price=price;}
}
