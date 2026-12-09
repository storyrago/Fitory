package com.fitory.product.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.MapKeyEnumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/** 상품의 사이즈 옵션. 이 번호가 "어떤 상품의 어떤 사이즈"를 가리키는 이름이다. */
@Entity
@Table(name = "product_variants")
public class ProductVariant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    private String sizeLabel;
    private int sortOrder;

    /** variant_measurements 테이블의 행들을 (항목 → 값) 맵으로 읽는다. 항목당 한 줄이다. */
    @ElementCollection
    @CollectionTable(name = "variant_measurements", joinColumns = @JoinColumn(name = "variant_id"))
    @MapKeyColumn(name = "item")
    @MapKeyEnumerated(EnumType.STRING)
    @Column(name = "value_cm")
    private Map<MeasurementItem, BigDecimal> measurements = new HashMap<>();

    protected ProductVariant() {}

    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public String getSizeLabel() { return sizeLabel; }
    public int getSortOrder() { return sortOrder; }
    public Map<MeasurementItem, BigDecimal> getMeasurements() { return measurements; }
}
