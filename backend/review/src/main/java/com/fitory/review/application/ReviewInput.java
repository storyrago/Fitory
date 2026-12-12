package com.fitory.review.application;

import com.fitory.review.domain.Fit;
import java.util.List;

/** 쓰기와 고치기에 공통인 입력. fit과 photoKeys는 null이면 없음이다. 별점 범위는 API의 검증이 먼저 본다. */
public record ReviewInput(int rating, String content, Fit fit, List<String> photoKeys) {
}
