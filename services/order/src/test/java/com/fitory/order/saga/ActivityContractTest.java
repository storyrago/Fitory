package com.fitory.order.saga;

import static org.assertj.core.api.Assertions.assertThat;

import io.temporal.common.metadata.POJOActivityInterfaceMetadata;
import io.temporal.common.metadata.POJOActivityMethodMetadata;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * product, payment와 맞춘 약속. 액티비티 이름과 record 필드 이름이 JSON으로 오가므로 한쪽만 바꾸면 사가가 깨진다.
 */
class ActivityContractTest {

    private static List<String> activityNames(Class<?> activityInterface) {
        return POJOActivityInterfaceMetadata.newInstance(activityInterface).getMethodsMetadata().stream()
                .map(POJOActivityMethodMetadata::getActivityTypeName)
                .toList();
    }

    private static List<String> fieldNames(Class<? extends Record> type) {
        return Arrays.stream(type.getRecordComponents()).map(RecordComponent::getName).toList();
    }

    @Test
    void N1_액티비티_이름() {
        assertThat(activityNames(StockActivities.class))
                .containsExactlyInAnyOrder("ReserveStock", "RestoreStock", "RestoreStockForCancellation");
        assertThat(activityNames(PaymentActivities.class))
                .containsExactlyInAnyOrder("RequestPayment", "CancelPayment", "RefundPayment");
        assertThat(activityNames(OrderActivities.class))
                .containsExactlyInAnyOrder("MarkConfirmed", "MarkFailed", "MarkCancellationCompleted");
    }

    @Test
    void N2_record_필드_이름() {
        assertThat(fieldNames(ReserveStockCommand.class)).containsExactly("orderId", "lines");
        assertThat(fieldNames(ReserveStockCommand.Line.class)).containsExactly("variantId", "quantity");
        assertThat(fieldNames(ReserveStockResult.class)).containsExactly("reserved", "shortVariantIds");
        assertThat(fieldNames(RequestPaymentCommand.class)).containsExactly("orderId", "amount");
        assertThat(fieldNames(PaymentResult.class)).containsExactly("approved", "declineReason");
        assertThat(fieldNames(RefundPaymentCommand.class)).containsExactly("cancellationId", "orderId", "amount");
        assertThat(fieldNames(RestoreStockForCancellationCommand.class))
                .containsExactly("cancellationId", "orderId", "lines");
        assertThat(fieldNames(RestoreStockForCancellationCommand.Line.class)).containsExactly("variantId", "quantity");
    }
}
