package com.fitory.size.api;

import com.fitory.size.domain.FitFeedback;

/** fitFeedback이 null이거나 빠지면 표시를 지운다. 없는 값은 본문을 읽지 못해 400이다. */
public record FitFeedbackRequest(FitFeedback fitFeedback) {}
