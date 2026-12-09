package com.fitory.size.application;

import com.fitory.size.domain.Fit;
import com.fitory.size.domain.SizeSystem;

/** 평소 사이즈 입력. 모두 null일 수 있다. */
public record UsualSizeInput(SizeSystem topSystem, String topLabel, SizeSystem bottomSystem, String bottomLabel,
                             Fit usualFit) {
}
