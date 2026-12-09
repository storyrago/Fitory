package com.fitory.size.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

/** 몸 둘레에 더하는 옷의 여유분(둘레 cm). 읽기만 한다. */
@Entity
@Table(name = "fit_eases")
@IdClass(FitEase.Key.class)
public class FitEase {

    @Id
    @Enumerated(EnumType.STRING)
    private Category category;

    @Id
    @Enumerated(EnumType.STRING)
    private Fit fit;

    @Id
    @Enumerated(EnumType.STRING)
    private MeasurementItem item;

    private BigDecimal easeCm;
    private String source;
    private boolean hypothesis;

    protected FitEase() {}

    public Category getCategory() { return category; }
    public Fit getFit() { return fit; }
    public MeasurementItem getItem() { return item; }
    public BigDecimal getEaseCm() { return easeCm; }
    public String getSource() { return source; }
    public boolean isHypothesis() { return hypothesis; }

    public static class Key implements Serializable {

        private Category category;
        private Fit fit;
        private MeasurementItem item;

        public Key() {}

        public Key(Category category, Fit fit, MeasurementItem item) {
            this.category = category;
            this.fit = fit;
            this.item = item;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Key k && category == k.category && fit == k.fit && item == k.item;
        }

        @Override
        public int hashCode() {
            return Objects.hash(category, fit, item);
        }
    }
}
