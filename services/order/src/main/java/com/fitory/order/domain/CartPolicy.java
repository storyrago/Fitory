package com.fitory.order.domain;

public final class CartPolicy {

    public static final int MAX_QUANTITY = 10;
    public static final int MAX_LINES = 50;

    private CartPolicy() {}

    public static boolean validQuantity(int quantity) {
        return quantity >= 1 && quantity <= MAX_QUANTITY;
    }
}
