package com.gemsquora.product;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name="products")
public class Product {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true, length=180) private String slug;
    @Column(nullable=false, length=250) private String name;
    @Column(columnDefinition="text") private String description;
    @Column(length=500) private String shortDescription;
    @Column(nullable=false,length=3) private String currency="INR";
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private ProductType productType;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private ProductStatus status=ProductStatus.DRAFT;
    @Column(nullable=false, precision=12, scale=2) private BigDecimal price;
    @Column(precision=12, scale=2) private BigDecimal compareAtPrice;
    @Column(length=100) private String sku;
    @Column(nullable=false) private boolean uniqueItem=false;
    @Column(nullable=false) private boolean featured=false;
    @Column(nullable=false) private int stockQuantity=0;
    @Column(nullable=false) private boolean trackInventory=true;
    @Column(nullable=false) private int lowStockThreshold=2;
    @Column(nullable=false) private int reservedQuantity=0;
    @Column(nullable=false) private int soldQuantity=0;
    @Column(length=100) private String gemstoneSpecies;
    @Column(length=100) private String variety;
    @Column(precision=8, scale=3) private BigDecimal caratWeight;
    @Column(length=80) private String shape;
    @Column(length=80) private String clarity;
    @Column(length=80) private String cut;
    @Column(length=120) private String dimensions;
    @Column(length=100) private String color;
    @Column(length=100) private String origin;
    @Column(length=100) private String treatment;
    @Column(length=100) private String certificationLab;
    @Column(length=100) private String certificateNumber;
    @Column(length=120) private String material;
    @Column(length=120) private String jewelleryType;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="category_id") private com.gemsquora.category.Category category;
    @Column(nullable=false) private Instant createdAt=Instant.now();
    @Column(nullable=false) private Instant updatedAt=Instant.now();
    @OneToMany(mappedBy="product", cascade=CascadeType.ALL, orphanRemoval=true) private List<ProductMedia> media=new ArrayList<>();
    @OneToMany(mappedBy="product", cascade=CascadeType.ALL, orphanRemoval=true) private List<ProductVariant> variants=new ArrayList<>();

    @PreUpdate void onUpdate(){updatedAt=Instant.now();}
    public Product(){}
    public Long getId(){return id;} public String getSlug(){return slug;} public void setSlug(String v){slug=v;}
    public String getName(){return name;} public void setName(String v){name=v;}
    public String getDescription(){return description;} public void setDescription(String v){description=v;}
    public String getShortDescription(){return shortDescription;} public void setShortDescription(String v){shortDescription=v;}
    public String getCurrency(){return currency;} public void setCurrency(String v){currency=v;}
    public ProductType getProductType(){return productType;} public void setProductType(ProductType v){productType=v;}
    public ProductStatus getStatus(){return status;} public void setStatus(ProductStatus v){status=v;}
    public BigDecimal getPrice(){return price;} public void setPrice(BigDecimal v){price=v;}
    public BigDecimal getCompareAtPrice(){return compareAtPrice;} public void setCompareAtPrice(BigDecimal v){compareAtPrice=v;}
    public String getSku(){return sku;} public void setSku(String v){sku=v;}
    public boolean isUniqueItem(){return uniqueItem;} public void setUniqueItem(boolean v){uniqueItem=v;}
    public boolean isFeatured(){return featured;} public void setFeatured(boolean v){featured=v;}
    public int getStockQuantity(){return stockQuantity;} public void setStockQuantity(int v){stockQuantity=v;}
    public boolean isTrackInventory(){return trackInventory;} public void setTrackInventory(boolean v){trackInventory=v;}
    public int getLowStockThreshold(){return lowStockThreshold;} public void setLowStockThreshold(int v){lowStockThreshold=v;}
    public int getReservedQuantity(){return reservedQuantity;} public void setReservedQuantity(int v){reservedQuantity=v;}
    public int getSoldQuantity(){return soldQuantity;} public void setSoldQuantity(int v){soldQuantity=v;}
    public String getGemstoneSpecies(){return gemstoneSpecies;} public void setGemstoneSpecies(String v){gemstoneSpecies=v;}
    public String getVariety(){return variety;} public void setVariety(String v){variety=v;}
    public BigDecimal getCaratWeight(){return caratWeight;} public void setCaratWeight(BigDecimal v){caratWeight=v;}
    public String getShape(){return shape;} public void setShape(String v){shape=v;}
    public String getClarity(){return clarity;} public void setClarity(String v){clarity=v;}
    public String getCut(){return cut;} public void setCut(String v){cut=v;}
    public String getDimensions(){return dimensions;} public void setDimensions(String v){dimensions=v;}
    public String getColor(){return color;} public void setColor(String v){color=v;}
    public String getOrigin(){return origin;} public void setOrigin(String v){origin=v;}
    public String getTreatment(){return treatment;} public void setTreatment(String v){treatment=v;}
    public String getCertificationLab(){return certificationLab;} public void setCertificationLab(String v){certificationLab=v;}
    public String getCertificateNumber(){return certificateNumber;} public void setCertificateNumber(String v){certificateNumber=v;}
    public String getMaterial(){return material;} public void setMaterial(String v){material=v;}
    public com.gemsquora.category.Category getCategory(){return category;} public void setCategory(com.gemsquora.category.Category v){category=v;}
    public String getJewelleryType(){return jewelleryType;} public void setJewelleryType(String v){jewelleryType=v;}
    public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
    public List<ProductMedia> getMedia(){return media;} public List<ProductVariant> getVariants(){return variants;}
    public void setVariants(List<ProductVariant> items){variants.clear();variants.addAll(items);}
    public void addMedia(String url,MediaType type,String alt,int order){media.add(new ProductMedia(this,url,type,alt,order));}
    public ProductMedia addMedia(ProductMedia item){media.add(item);return item;}
    public void setPrimaryMedia(ProductMedia selected){for(ProductMedia item:media){item.setPrimary(false);if(item.getType()==MediaType.IMAGE&&item.getMediaRole()==MediaRole.PRIMARY_IMAGE)item.setMediaRole(MediaRole.GALLERY);}selected.setPrimary(true);selected.setMediaRole(MediaRole.PRIMARY_IMAGE);}
    public void removeMedia(int index){if(index>=0&&index<media.size())media.remove(index);}
    public void removeMedia(ProductMedia item){media.remove(item);}
}
