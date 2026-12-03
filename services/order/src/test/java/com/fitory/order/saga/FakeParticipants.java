package com.fitory.order.saga;

import com.fitory.order.domain.FailureReason;
import io.temporal.activity.Activity;
import io.temporal.failure.ApplicationFailure;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 워크플로 테스트용 가짜 product, payment, order 액티비티. 세 가짜가 호출 순서를 하나의 목록에 기록한다.
 * 정상으로 끝난 호출과 응답하지 않은 호출만 기록하고, 예외로 끝난 시도는 횟수만 센다.
 */
class FakeParticipants {

    enum Behavior { OK, REJECT, NO_RESPONSE }

    final List<String> calls = Collections.synchronizedList(new ArrayList<>());

    final FakeStock stock = new FakeStock();
    final FakePayment payment = new FakePayment();
    final FakeOrder order = new FakeOrder();

    List<String> calls() {
        synchronized (calls) {
            return List.copyOf(calls);
        }
    }

    /** 응답하지 않는다. 워크플로는 시간 초과로만 끝을 안다 */
    private static <T> T noResponse() {
        Activity.getExecutionContext().doNotCompleteOnReturn();
        return null;
    }

    /** 시도 횟수를 세고, 처음 failures번은 예외를 던진다 */
    private static void failFirst(AtomicInteger attempts, int failures) {
        int attempt = attempts.incrementAndGet();
        if (attempt <= failures) {
            throw new IllegalStateException("일시 오류 " + attempt);
        }
    }

    class FakeStock implements StockActivities {

        Behavior reserve = Behavior.OK;
        int reserveFailures;
        int restoreFailures;
        final AtomicInteger reserveAttempts = new AtomicInteger();
        final AtomicInteger restoreAttempts = new AtomicInteger();

        @Override
        public ReserveStockResult reserveStock(ReserveStockCommand command) {
            failFirst(reserveAttempts, reserveFailures);
            calls.add("reserveStock");
            return switch (reserve) {
                case OK -> new ReserveStockResult(true, List.of());
                case REJECT -> new ReserveStockResult(false,
                        command.lines().stream().map(ReserveStockCommand.Line::variantId).toList());
                case NO_RESPONSE -> noResponse();
            };
        }

        @Override
        public void restoreStock(long orderId) {
            failFirst(restoreAttempts, restoreFailures);
            calls.add("restoreStock");
        }

        @Override
        public void restoreStockForCancellation(RestoreStockForCancellationCommand command) {
            calls.add("restoreStockForCancellation");
        }
    }

    class FakePayment implements PaymentActivities {

        Behavior request = Behavior.OK;
        int cancelFailures;
        final AtomicInteger cancelAttempts = new AtomicInteger();
        int refundFailures;
        /** 기록과 맞지 않는 환불처럼 재시도하지 않을 실패로 끝낸다 */
        boolean refundRejected;
        final AtomicInteger refundAttempts = new AtomicInteger();

        @Override
        public PaymentResult requestPayment(RequestPaymentCommand command) {
            calls.add("requestPayment");
            return switch (request) {
                case OK -> new PaymentResult(true, null);
                case REJECT -> new PaymentResult(false, "CARD_DECLINED");
                case NO_RESPONSE -> noResponse();
            };
        }

        @Override
        public void cancelPayment(long orderId) {
            failFirst(cancelAttempts, cancelFailures);
            calls.add("cancelPayment");
        }

        @Override
        public void refundPayment(RefundPaymentCommand command) {
            failFirst(refundAttempts, refundFailures);
            if (refundRejected) {
                throw ApplicationFailure.newNonRetryableFailure("환불 거부", "RefundRejected");
            }
            calls.add("refundPayment");
        }
    }

    class FakeOrder implements OrderActivities {

        @Override
        public void markConfirmed(long orderId) {
            calls.add("markConfirmed");
        }

        @Override
        public void markFailed(long orderId, FailureReason reason) {
            calls.add("markFailed:" + reason.name());
        }

        @Override
        public void markCancellationCompleted(long cancellationId) {
            calls.add("markCancellationCompleted");
        }
    }
}
