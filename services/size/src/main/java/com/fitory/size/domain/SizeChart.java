package com.fitory.size.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** 표준 사이즈표 한 칸. 라벨 하나의 몸 치수 범위. 읽기만 한다. */
@Entity
@Table(name = "size_charts")
@IdClass(SizeChart.Key.class)
public class SizeChart {

    @Id
    @Enumerated(EnumType.STRING)
    private SizeSystem system;

    @Id
    private String label;

    @Id
    @Enumerated(EnumType.STRING)
    private MeasurementItem item;

    private BigDecimal minCm;
    private BigDecimal maxCm;
    private String source;

    protected SizeChart() {}

    /** 범위의 가운데 값. 소수 둘째 자리에서 반올림한다. */
    public BigDecimal midCm() {
        return minCm.add(maxCm).divide(BigDecimal.TWO, 2, RoundingMode.HALF_UP);
    }

    public SizeSystem getSystem() { return system; }
    public String getLabel() { return label; }
    public MeasurementItem getItem() { return item; }
    public BigDecimal getMinCm() { return minCm; }
    public BigDecimal getMaxCm() { return maxCm; }
    public String getSource() { return source; }

    public static class Key implements Serializable {

        private SizeSystem system;
        private String label;
        private MeasurementItem item;

        public Key() {}

        public Key(SizeSystem system, String label, MeasurementItem item) {
            this.system = system;
            this.label = label;
            this.item = item;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Key k && system == k.system && Objects.equals(label, k.label) && item == k.item;
        }

        @Override
        public int hashCode() {
            return Objects.hash(system, label, item);
        }
    }
}
