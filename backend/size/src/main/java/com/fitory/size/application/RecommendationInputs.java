package com.fitory.size.application;

import com.fitory.size.domain.FitPreference;
import com.fitory.size.domain.recommend.Candidate;
import java.util.List;
import java.util.Optional;

/** 한 회원의 한 카테고리 추천에 쓰는 후보와 저장된 선호. */
public record RecommendationInputs(List<Candidate> candidates, Optional<FitPreference> preference) {}
