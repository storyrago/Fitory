package com.fitory.product.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.Generated;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "brand_id")
    private Brand brand;

    @Enumerated(EnumType.STRING)
    private Category category;

    private String subType;

    @Enumerated(EnumType.STRING)
    private Fit fit;

    /** 상의·아우터만 값이 있다. 바지는 null이다. */
    @Enumerated(EnumType.STRING)
    private ShoulderType shoulderType;

    /** 바지만 값이 있다. 상의·아우터는 null이다. */
    @Enumerated(EnumType.STRING)
    private Silhouette silhouette;

    private String name;
    private String description;
    private int listPrice;
    private int discountRate;

    /** DB가 계산하는 생성 컬럼이다. JPA는 읽기만 하고 INSERT와 UPDATE에 넣지 않는다. */
    @Generated
    @Column(insertable = false, updatable = false)
    private Integer salePrice;

    @Enumerated(EnumType.STRING)
    private ProductStatus status;

    private Instant createdAt;

    @OneToMany(mappedBy = "product")
    @OrderBy("sortOrder, id")
    private List<ProductImage> images = new ArrayList<>();

    @OneToMany(mappedBy = "product")
    @OrderBy("sortOrder, id")
    private List<ProductVariant> variants = new ArrayList<>();

    protected Product() {}

    public Long getId() { return id; }
    public Brand getBrand() { return brand; }
    public Category getCategory() { return category; }
    public String getSubType() { return subType; }
    public Fit getFit() { return fit; }
    public ShoulderType getShoulderType() { return shoulderType; }
    public Silhouette getSilhouette() { return silhouette; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getListPrice() { return listPrice; }
    public int getDiscountRate() { return discountRate; }
    public int getSalePrice() { return salePrice; }
    public ProductStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public List<ProductImage> getImages() { return images; }
    public List<ProductVariant> getVariants() { return variants; }
}
