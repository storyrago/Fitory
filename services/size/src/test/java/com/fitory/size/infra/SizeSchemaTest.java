package com.fitory.size.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.FitFeedback;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.ProcessedEventRepository;
import com.fitory.size.domain.ReferenceGarment;
import com.fitory.size.domain.ReferenceGarmentRepository;
import com.fitory.size.domain.ShoulderType;
import com.fitory.size.domain.SubType;
import com.fitory.size.support.IntegrationTest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionTemplate;

class SizeSchemaTest extends IntegrationTest {

    @Autowired
    ReferenceGarmentRepository garments;

    @Autowired
    ProcessedEventRepository processed;

    @Autowired
    TransactionTemplate tx;

    private static ReferenceGarment garment(long memberId, long orderLineId) {
        return new ReferenceGarment(memberId, 1, orderLineId, 12, 45, "브랜드A", "반팔티", "L",
                Category.TOP, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, ShoulderType.NORMAL, null,
                2, Instant.parse("2026-12-08T10:00:00Z"),
                Map.of(MeasurementItem.CHEST, new BigDecimal("55.0"), MeasurementItem.TOTAL_LENGTH, new BigDecimal("72.0")));
    }

    @Test
    void 취소_수량은_주문_수량을_넘을_수_없다() {
        assertThatThrownBy(() -> jdbc.sql("""
                INSERT INTO reference_garments (member_id, order_id, order_line_id, product_id, variant_id, brand_name,
                    product_name, size_label, category, sub_type, fit, shoulder_type, silhouette, quantity,
                    cancelled_quantity, included, purchased_at)
                VALUES (3, 1, 10, 12, 45, 'A', '티', 'L', 'TOP', 'SHORT_SLEEVE_TEE', 'REGULAR', 'NORMAL', NULL, 1, 2, true, now())""")
                .update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 주문_줄_하나에_기준_옷은_하나다() {
        garments.saveAndFlush(garment(3, 10));

        assertThatThrownBy(() -> garments.saveAndFlush(garment(3, 10)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 평소_사이즈는_표기와_라벨이_함께_있다() {
        assertThatThrownBy(() -> jdbc.sql("""
                INSERT INTO member_size_profiles (member_id, top_system, top_label, updated_at)
                VALUES (3, 'KR_TOP_LETTER', NULL, now())""").update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 기준_옷을_실측과_함께_읽는다() {
        long id = garments.saveAndFlush(garment(3, 10)).getId();

        tx.executeWithoutResult(s -> {
            List<ReferenceGarment> mine = garments.findByMemberIdAndCategory(3, Category.TOP);
            assertThat(mine).hasSize(1);
            assertThat(mine.getFirst().getMeasurements()).containsOnlyKeys(MeasurementItem.CHEST, MeasurementItem.TOTAL_LENGTH);
            assertThat(mine.getFirst().getMeasurements().get(MeasurementItem.CHEST)).isEqualByComparingTo("55.0");

            assertThat(garments.findByIdAndMemberId(id, 4)).isEmpty();
            assertThat(garments.findByIdAndMemberId(id, 3)).isPresent();
            assertThat(garments.findByOrderLineId(10)).isPresent();
            assertThat(garments.existsByOrderLineId(10)).isTrue();
            assertThat(garments.existsByOrderLineId(11)).isFalse();
        });
    }

    @Test
    void 처리한_이벤트는_한_번만_기록된다() {
        UUID eventId = UUID.randomUUID();

        Integer first = tx.execute(s -> processed.insertIfAbsent(eventId, Instant.now()));
        Integer second = tx.execute(s -> processed.insertIfAbsent(eventId, Instant.now()));

        assertThat(first).isEqualTo(1);
        assertThat(second).isZero();
        assertThat(processed.count()).isEqualTo(1);
    }

    @Test
    void 핏_표시를_저장해_다시_읽고_없는_값은_DB가_거절한다() {
        Instant at = Instant.parse("2026-12-09T01:00:00Z");
        Long id = tx.execute(s -> {
            ReferenceGarment g = garment(1, 7001);
            g.markFitFeedback(FitFeedback.LOOSE, at);
            return garments.save(g).getId();
        });

        ReferenceGarment read = tx.execute(s -> garments.findById(id).orElseThrow());
        assertThat(read.getFitFeedback()).isEqualTo(FitFeedback.LOOSE);
        assertThat(read.getFitFeedbackAt()).isEqualTo(at);
        assertThatThrownBy(() -> jdbc.sql("UPDATE reference_garments SET fit_feedback = 'GREAT' WHERE id = ?")
                .param(id).update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
