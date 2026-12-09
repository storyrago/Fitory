package com.fitory.size.domain;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FitPreferenceRepository extends JpaRepository<FitPreferenceSetting, FitPreferenceSetting.Key> {

    Optional<FitPreferenceSetting> findByMemberIdAndCategory(long memberId, Category category);
}
