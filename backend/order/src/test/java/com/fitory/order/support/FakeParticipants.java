package com.fitory.order.support;

import com.fitory.order.saga.PaymentActivities;
import com.fitory.order.saga.PaymentResult;
import com.fitory.order.saga.RefundPaymentCommand;
import com.fitory.order.saga.RequestPaymentCommand;
import com.fitory.order.saga.ReserveStockCommand;
import com.fitory.order.saga.ReserveStockResult;
import com.fitory.order.saga.RestoreStockForCancellationCommand;
import com.fitory.order.saga.StockActivities;
import io.temporal.spring.boot.ActivityImpl;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Component;

/**
 * Spring 테스트의 Temporal 테스트 서버에서 product와 payment 대신 일하는 가짜 액티비티.
 * 자동 등록 패키지(com.fitory.order) 안에 있어 작업자에 등록된다. 기본은 재고 차감 성공, 결제 승인이다.
 */
public final class FakeParticipants {

    private FakeParticipants() {}

    @Component
    @ActivityImpl(taskQueues = "product")
    public static class Stock implements StockActivities {

        private final List<Long> reserved = new CopyOnWriteArrayList<>();
        private final List<Long> restored = new CopyOnWriteArrayList<>();
        private final List<RestoreStockForCancellationCommand> restoredForCancellation = new CopyOnWriteArrayList<>();
        private volatile boolean outOfStock;

        public void outOfStock(boolean outOfStock) {
            this.outOfStock = outOfStock;
        }

        /** reserveStock을 받은 주문 번호. 받은 순서대로. */
        public List<Long> reserved() {
            return List.copyOf(reserved);
        }

        /** restoreStock을 받은 주문 번호. 받은 순서대로. */
        public List<Long> restored() {
            return List.copyOf(restored);
        }

        /** restoreStockForCancellation을 받은 요청. 받은 순서대로. */
        public List<RestoreStockForCancellationCommand> restoredForCancellation() {
            return List.copyOf(restoredForCancellation);
        }

        public void reset() {
            reserved.clear();
            restored.clear();
            restoredForCancellation.clear();
            outOfStock = false;
        }

        @Override
        public ReserveStockResult reserveStock(ReserveStockCommand command) {
            reserved.add(command.orderId());
            if (outOfStock) {
                return new ReserveStockResult(false,
                        command.lines().stream().map(ReserveStockCommand.Line::variantId).toList());
            }
            return new ReserveStockResult(true, List.of());
        }

        @Override
        public void restoreStock(long orderId) {
            restored.add(orderId);
        }

        @Override
        public void restoreStockForCancellation(RestoreStockForCancellationCommand command) {
            restoredForCancellation.add(command);
        }
    }

    @Component
    @ActivityImpl(taskQueues = "payment")
    public static class Payment implements PaymentActivities {

        private final List<Long> requested = new CopyOnWriteArrayList<>();
        private final List<Long> cancelled = new CopyOnWriteArrayList<>();
        private final List<RefundPaymentCommand> refunded = new CopyOnWriteArrayList<>();
        private volatile boolean decline;

        public void decline(boolean decline) {
            this.decline = decline;
        }

        public List<Long> requested() {
            return List.copyOf(requested);
        }

        public List<Long> cancelled() {
            return List.copyOf(cancelled);
        }

        /** refundPayment를 받은 요청. 받은 순서대로. */
        public List<RefundPaymentCommand> refunded() {
            return List.copyOf(refunded);
        }

        public void reset() {
            requested.clear();
            cancelled.clear();
            refunded.clear();
            decline = false;
        }

        @Override
        public PaymentResult requestPayment(RequestPaymentCommand command) {
            requested.add(command.orderId());
            return decline ? new PaymentResult(false, "CARD_DECLINED") : new PaymentResult(true, null);
        }

        @Override
        public void cancelPayment(long orderId) {
            cancelled.add(orderId);
        }

        @Override
        public void refundPayment(RefundPaymentCommand command) {
            refunded.add(command);
        }
    }
}
