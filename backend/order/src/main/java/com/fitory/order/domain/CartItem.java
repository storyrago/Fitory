package com.fitory.order.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 장바구니 한 줄. 상품명과 가격은 저장하지 않고 볼 때마다 product에 묻는다. */
@Entity
@Table(name = "cart_items")
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long memberId;
    private Long variantId;
    private int quantity;
    private Instant createdAt;
    private Instant updatedAt;

    protected CartItem() {}

    public CartItem(long memberId, long variantId, int quantity, Instant now) {
        requireValid(quantity);
        this.memberId = memberId;
        this.variantId = variantId;
        this.quantity = quantity;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void add(int more, Instant now) {
        changeQuantity(quantity + more, now);
    }

    public void changeQuantity(int newQuantity, Instant now) {
        requireValid(newQuantity);
        this.quantity = newQuantity;
        this.updatedAt = now;
    }

    private static void requireValid(int quantity) {
        if (!CartPolicy.validQuantity(quantity)) {
            throw new IllegalArgumentException("수량은 1~" + CartPolicy.MAX_QUANTITY + "이어야 합니다: " + quantity);
        }
    }

    public Long getId() { return id; }
    public Long getMemberId() { return memberId; }
    public Long getVariantId() { return variantId; }
    public int getQuantity() { return quantity; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
