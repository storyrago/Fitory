package com.fitory.product.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "product_images")
public class ProductImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    /** MAIN, SUB, DETAIL */
    private String type;

    private String path;
    private int sortOrder;

    protected ProductImage() {}

    public Long getId() { return id; }
    public String getType() { return type; }
    public String getPath() { return path; }
    public int getSortOrder() { return sortOrder; }
}
