package com.fitory.size.application;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.MemberSizeProfile;
import com.fitory.size.domain.MemberSizeProfileRepository;
import com.fitory.size.domain.SizeChartLabel;
import com.fitory.size.domain.SizeChartRepository;
import com.fitory.size.domain.SizeSystem;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SizeProfileService {

    private static final String NOT_A_LABEL = "고를 수 있는 사이즈가 아닙니다.";

    private final MemberSizeProfileRepository profiles;
    private final SizeChartRepository charts;
    private final Clock clock;

    public SizeProfileService(MemberSizeProfileRepository profiles, SizeChartRepository charts, Clock clock) {
        this.profiles = profiles;
        this.charts = charts;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Optional<MemberSizeProfile> find(long memberId) {
        return profiles.findById(memberId);
    }

    /** 통째로 바꾼다. 라벨은 size_charts에 있는 값만 받는다. */
    @Transactional
    public MemberSizeProfile save(long memberId, UsualSizeInput input) {
        requireValid(input.topSystem(), input.topLabel(), Category.TOP, "topSystem", "topLabel");
        requireValid(input.bottomSystem(), input.bottomLabel(), Category.BOTTOM, "bottomSystem", "bottomLabel");
        MemberSizeProfile profile = profiles.findById(memberId).orElseGet(() -> new MemberSizeProfile(memberId));
        profile.change(input.topSystem(), input.topLabel(), input.bottomSystem(), input.bottomLabel(),
                input.usualFit(), clock.instant());
        return profiles.save(profile);
    }

    /** 표기별로 고를 수 있는 라벨. 표기는 SizeSystem 선언 순서, 라벨은 작은 사이즈부터. */
    @Transactional(readOnly = true)
    public Map<SizeSystem, List<String>> options() {
        Map<SizeSystem, List<String>> options = new LinkedHashMap<>();
        for (SizeSystem system : SizeSystem.values()) {
            options.put(system, new ArrayList<>());
        }
        for (SizeChartLabel l : charts.findLabels()) {
            options.get(l.system()).add(l.label());
        }
        return options;
    }

    private void requireValid(SizeSystem system, String label, Category category, String systemField,
                              String labelField) {
        if (system == null && label == null) {
            return;
        }
        if (system == null) {
            throw ApiException.field(ErrorCode.INVALID_INPUT, systemField, "사이즈 표기를 골라 주세요.");
        }
        if (system.category() != category) {
            String message = category == Category.TOP ? "상의 사이즈 표기가 아닙니다." : "바지 사이즈 표기가 아닙니다.";
            throw ApiException.field(ErrorCode.INVALID_INPUT, systemField, message);
        }
        if (label == null || !charts.existsBySystemAndLabel(system, label)) {
            throw ApiException.field(ErrorCode.INVALID_INPUT, labelField, NOT_A_LABEL);
        }
    }
}
