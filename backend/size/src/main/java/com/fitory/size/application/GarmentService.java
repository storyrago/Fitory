package com.fitory.size.application;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.FitFeedback;
import com.fitory.size.domain.ReferenceGarment;
import com.fitory.size.domain.ReferenceGarmentRepository;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GarmentService {

    private final ReferenceGarmentRepository garments;
    private final Clock clock;

    public GarmentService(ReferenceGarmentRepository garments, Clock clock) {
        this.garments = garments;
        this.clock = clock;
    }

    /** 같은 카테고리의 내 기준 옷. 전부 취소된 옷은 기준이 될 수 없으므로 보여 주지 않는다. 최근 구매 순. */
    @Transactional(readOnly = true)
    public List<GarmentView> list(long memberId, Category category) {
        return garments.findByMemberIdAndCategory(memberId, category).stream()
                .filter(g -> g.remainingQuantity() > 0)
                .sorted(CandidateReader.NEWEST_FIRST)
                .map(GarmentView::from)
                .toList();
    }

    /** 다른 회원의 옷이면 없는 옷과 같이 404. */
    @Transactional
    public GarmentView changeIncluded(long memberId, long garmentId, boolean included) {
        ReferenceGarment garment = garments.findByIdAndMemberId(garmentId, memberId)
                .orElseThrow(() -> new ApiException(ErrorCode.GARMENT_NOT_FOUND));
        garment.setIncluded(included);
        return GarmentView.from(garment);
    }

    /** 핏 표시를 붙이거나 지운다(null). 다른 회원의 옷이면 없는 옷과 같이 404. */
    @Transactional
    public GarmentView changeFitFeedback(long memberId, long garmentId, FitFeedback feedback) {
        ReferenceGarment garment = garments.findByIdAndMemberId(garmentId, memberId)
                .orElseThrow(() -> new ApiException(ErrorCode.GARMENT_NOT_FOUND));
        garment.markFitFeedback(feedback, clock.instant());
        return GarmentView.from(garment);
    }
}
