package com.fitory.product.domain;

public enum MeasurementItem {
    TOTAL_LENGTH("총장"), SHOULDER("어깨너비"), CHEST("가슴단면"), SLEEVE("소매길이"),
    WAIST("허리단면"), HIP("엉덩이단면"), THIGH("허벅지단면"), RISE("밑위"), HEM("밑단단면");

    private final String displayName;

    MeasurementItem(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() { return displayName; }
}
