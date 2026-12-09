package com.fitory.size.application;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.FitPreferenceRepository;
import com.fitory.size.domain.FitPreferenceSetting;
import com.fitory.size.domain.MemberSizeProfileRepository;
import com.fitory.size.domain.ReferenceGarment;
import com.fitory.size.domain.ReferenceGarmentRepository;
import com.fitory.size.domain.recommend.Candidate;
import com.fitory.size.domain.recommend.UsualSizeConverter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 6.1 후보 모으기. 같은 카테고리의 쓸 수 있는 기준 옷(최근 구매 순)과, TOP·BOTTOM이면 평소 사이즈.
 * product 호출과 분리해 DB 연결을 HTTP 응답을 기다리는 동안 잡고 있지 않게 한다.
 */
@Component
public class CandidateReader {

    static final Comparator<ReferenceGarment> NEWEST_FIRST =
            Comparator.comparing(ReferenceGarment::getPurchasedAt).reversed()
                    .thenComparing(ReferenceGarment::getId, Comparator.reverseOrder());

    private final ReferenceGarmentRepository garments;
    private final MemberSizeProfileRepository profiles;
    private final FitPreferenceRepository preferences;
    private final UsualSizeConverter usualSizes;

    public CandidateReader(ReferenceGarmentRepository garments, MemberSizeProfileRepository profiles,
                           FitPreferenceRepository preferences, UsualSizeConverter usualSizes) {
        this.garments = garments;
        this.profiles = profiles;
        this.preferences = preferences;
        this.usualSizes = usualSizes;
    }

    @Transactional(readOnly = true)
    public RecommendationInputs read(long memberId, Category category) {
        List<Candidate> candidates = new ArrayList<>();
        garments.findByMemberIdAndCategory(memberId, category).stream()
                .filter(ReferenceGarment::isUsable)
                .sorted(NEWEST_FIRST)
                .map(CandidateReader::toCandidate)
                .forEach(candidates::add);
        // 2-A에서 OUTER는 평소 사이즈를 쓰지 않는다(UsualSizeConverter도 빈 값을 준다)
        if (category != Category.OUTER) {
            profiles.findById(memberId)
                    .flatMap(profile -> usualSizes.toCandidate(profile, category, profile.getUsualFit()))
                    .ifPresent(candidates::add);
        }
        return new RecommendationInputs(candidates,
                preferences.findByMemberIdAndCategory(memberId, category).map(FitPreferenceSetting::getPreference));
    }

    static Candidate toCandidate(ReferenceGarment g) {
        return new Candidate(g.getBrandName() + " " + g.getProductName(), g.getId(), false, g.getCategory(),
                g.getSubType(), g.getFit(), g.getFitFeedback(), g.getShoulderType(), g.getSilhouette(),
                g.getMeasurements());
    }
}
