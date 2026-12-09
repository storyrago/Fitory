package com.fitory.size.api;

import com.fitory.size.application.UsualSizeInput;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.SizeSystem;

/** 모두 비워 둘 수 있다. 표기와 라벨은 함께 보낸다. */
public record SizeProfileRequest(SizeSystem topSystem, String topLabel, SizeSystem bottomSystem, String bottomLabel,
                                 Fit usualFit) {

    UsualSizeInput toInput() {
        return new UsualSizeInput(topSystem, topLabel, bottomSystem, bottomLabel, usualFit);
    }
}
