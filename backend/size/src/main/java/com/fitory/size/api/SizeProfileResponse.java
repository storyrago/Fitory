package com.fitory.size.api;

import com.fitory.size.domain.Fit;
import com.fitory.size.domain.MemberSizeProfile;
import com.fitory.size.domain.SizeSystem;

/** 비어 있는 항목도 null로 내보낸다. 저장한 적이 없으면 모두 null. */
public record SizeProfileResponse(SizeSystem topSystem, String topLabel, SizeSystem bottomSystem, String bottomLabel,
                                  Fit usualFit) {

    static final SizeProfileResponse EMPTY = new SizeProfileResponse(null, null, null, null, null);

    static SizeProfileResponse from(MemberSizeProfile p) {
        return new SizeProfileResponse(p.getTopSystem(), p.getTopLabel(), p.getBottomSystem(), p.getBottomLabel(),
                p.getUsualFit());
    }
}
