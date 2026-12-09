package com.fitory.size.domain;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FitEaseRepository extends JpaRepository<FitEase, FitEase.Key> {

    /** 표에 없는 조합(예: OUTER)이면 빈 값. */
    default Optional<FitEase> find(Category category, Fit fit, MeasurementItem item) {
        return findById(new FitEase.Key(category, fit, item));
    }
}
