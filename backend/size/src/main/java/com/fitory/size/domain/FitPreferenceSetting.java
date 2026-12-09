package com.fitory.size.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.Objects;

/** 카테고리별로 근소할 때 고른 선호. */
@Entity
@Table(name = "fit_preferences")
@IdClass(FitPreferenceSetting.Key.class)
public class FitPreferenceSetting {

    @Id
    private Long memberId;

    @Id
    @Enumerated(EnumType.STRING)
    private Category category;

    @Enumerated(EnumType.STRING)
    private FitPreference preference;

    protected FitPreferenceSetting() {}

    public FitPreferenceSetting(long memberId, Category category, FitPreference preference) {
        this.memberId = memberId;
        this.category = category;
        this.preference = preference;
    }

    public void change(FitPreference preference) {
        this.preference = preference;
    }

    public Long getMemberId() { return memberId; }
    public Category getCategory() { return category; }
    public FitPreference getPreference() { return preference; }

    public static class Key implements Serializable {

        private Long memberId;
        private Category category;

        public Key() {}

        public Key(long memberId, Category category) {
            this.memberId = memberId;
            this.category = category;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Key k && Objects.equals(memberId, k.memberId) && category == k.category;
        }

        @Override
        public int hashCode() {
            return Objects.hash(memberId, category);
        }
    }
}
