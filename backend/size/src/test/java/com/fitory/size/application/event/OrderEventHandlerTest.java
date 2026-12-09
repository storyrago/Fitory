package com.fitory.size.application.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.size.application.product.ProductNotFoundException;
import com.fitory.size.application.product.ProductUnavailableException;
import com.fitory.size.application.product.VariantSizeInfo;
import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.ReferenceGarment;
import com.fitory.size.domain.ReferenceGarmentRepository;
import com.fitory.size.domain.ShoulderType;
import com.fitory.size.domain.Silhouette;
import com.fitory.size.domain.SubType;
import com.fitory.size.support.IntegrationTest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

public class OrderEventHandlerTest extends IntegrationTest {

    private static final Instant CONFIRMED_AT = Instant.parse("2026-12-08T10:00:00Z");

    @Autowired
    OrderEventHandler handler;

    @Autowired
    ReferenceGarmentRepository garments;

    @Autowired
    TransactionTemplate tx;

    public static VariantSizeInfo tee(long variantId) {
        return new VariantSizeInfo(12, variantId, "브랜드A", "반팔티", Category.TOP, SubType.SHORT_SLEEVE_TEE,
                Fit.REGULAR, ShoulderType.NORMAL, null, "L",
                Map.of(MeasurementItem.CHEST, new BigDecimal("55.0"), MeasurementItem.TOTAL_LENGTH, new BigDecimal("72.0")));
    }

    public static VariantSizeInfo denim(long variantId) {
        return new VariantSizeInfo(20, variantId, "브랜드B", "데님", Category.BOTTOM, SubType.DENIM,
                Fit.SEMI_OVER, null, Silhouette.TAPERED, "32",
                Map.of(MeasurementItem.WAIST, new BigDecimal("41.0"), MeasurementItem.THIGH, new BigDecimal("32.5")));
    }

    private static OrderConfirmedEvent confirmed(UUID eventId, OrderConfirmedEvent.Line... lines) {
        return new OrderConfirmedEvent(eventId, 1, 3, CONFIRMED_AT, List.of(lines));
    }

    private long processedCount() {
        return jdbc.sql("SELECT count(*) FROM processed_events").query(Long.class).single();
    }

    @Test
    void 확정_이벤트로_기준_옷과_실측을_만든다() {
        products.put(tee(45));
        products.put(denim(46));
        UUID eventId = UUID.randomUUID();

        boolean handled = handler.handle(confirmed(eventId,
                new OrderConfirmedEvent.Line(10, 45, 2), new OrderConfirmedEvent.Line(11, 46, 1)));

        assertThat(handled).isTrue();
        assertThat(processedCount()).isEqualTo(1);
        tx.executeWithoutResult(s -> {
            ReferenceGarment top = garments.findByOrderLineId(10).orElseThrow();
            assertThat(top.getMemberId()).isEqualTo(3);
            assertThat(top.getOrderId()).isEqualTo(1);
            assertThat(top.getProductId()).isEqualTo(12);
            assertThat(top.getVariantId()).isEqualTo(45);
            assertThat(top.getBrandName()).isEqualTo("브랜드A");
            assertThat(top.getProductName()).isEqualTo("반팔티");
            assertThat(top.getSizeLabel()).isEqualTo("L");
            assertThat(top.getCategory()).isEqualTo(Category.TOP);
            assertThat(top.getSubType()).isEqualTo(SubType.SHORT_SLEEVE_TEE);
            assertThat(top.getFit()).isEqualTo(Fit.REGULAR);
            assertThat(top.getShoulderType()).isEqualTo(ShoulderType.NORMAL);
            assertThat(top.getSilhouette()).isNull();
            assertThat(top.getQuantity()).isEqualTo(2);
            assertThat(top.getPurchasedAt()).isEqualTo(CONFIRMED_AT);
            assertThat(top.isUsable()).isTrue();
            assertThat(top.getMeasurements()).containsOnlyKeys(MeasurementItem.CHEST, MeasurementItem.TOTAL_LENGTH);
            assertThat(top.getMeasurements().get(MeasurementItem.CHEST)).isEqualByComparingTo("55.0");

            ReferenceGarment bottom = garments.findByOrderLineId(11).orElseThrow();
            assertThat(bottom.getCategory()).isEqualTo(Category.BOTTOM);
            assertThat(bottom.getSilhouette()).isEqualTo(Silhouette.TAPERED);
            assertThat(bottom.getShoulderType()).isNull();
            assertThat(bottom.getMeasurements().get(MeasurementItem.THIGH)).isEqualByComparingTo("32.5");
        });
    }

    @Test
    void 같은_이벤트는_한_번만_처리한다() {
        products.put(tee(45));
        products.put(denim(46));
        OrderConfirmedEvent event = confirmed(UUID.randomUUID(),
                new OrderConfirmedEvent.Line(10, 45, 2), new OrderConfirmedEvent.Line(11, 46, 1));
        handler.handle(event);

        boolean again = handler.handle(event);

        assertThat(again).isFalse();
        assertThat(garments.count()).isEqualTo(2);
        assertThat(products.variantCalls()).isEqualTo(2);
    }

    @Test
    void 이미_기준_옷이_있는_주문_줄은_건너뛴다() {
        products.put(tee(45));
        handler.handle(confirmed(UUID.randomUUID(), new OrderConfirmedEvent.Line(10, 45, 2)));

        boolean handled = handler.handle(confirmed(UUID.randomUUID(), new OrderConfirmedEvent.Line(10, 45, 2)));

        assertThat(handled).isTrue();
        assertThat(garments.count()).isEqualTo(1);
        assertThat(products.variantCalls()).isEqualTo(1);
    }

    @Test
    void 기준_옷이_없는_취소는_실패하고_기록하지_않는다() {
        OrderCancellationCompletedEvent event = new OrderCancellationCompletedEvent(UUID.randomUUID(), 1, 3, 7,
                List.of(new OrderCancellationCompletedEvent.Line(99, 1)));

        assertThatThrownBy(() -> handler.handle(event)).isInstanceOf(GarmentNotFoundException.class);
        assertThat(processedCount()).isZero();
    }

    @Test
    void product가_응답하지_않으면_실패하고_아무것도_남기지_않는다() {
        products.down(true);

        assertThatThrownBy(() -> handler.handle(confirmed(UUID.randomUUID(), new OrderConfirmedEvent.Line(10, 45, 2))))
                .isInstanceOf(ProductUnavailableException.class);
        assertThat(garments.count()).isZero();
        assertThat(processedCount()).isZero();
    }

    @Test
    void 한_줄이라도_실패하면_앞_줄의_기준_옷도_남지_않는다() {
        products.put(tee(45));

        assertThatThrownBy(() -> handler.handle(confirmed(UUID.randomUUID(),
                new OrderConfirmedEvent.Line(10, 45, 2), new OrderConfirmedEvent.Line(11, 99, 1))))
                .isInstanceOf(ProductNotFoundException.class);
        assertThat(garments.count()).isZero();
        assertThat(processedCount()).isZero();
    }
}
