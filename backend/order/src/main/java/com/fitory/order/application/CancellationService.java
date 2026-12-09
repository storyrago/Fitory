package com.fitory.order.application;

import com.fitory.order.domain.CancelReason;
import com.fitory.order.domain.CancellationLine;
import com.fitory.order.domain.CancellationStatus;
import com.fitory.order.domain.Order;
import com.fitory.order.domain.OrderCancellation;
import com.fitory.order.domain.OrderCancellationRepository;
import com.fitory.order.domain.OrderLine;
import com.fitory.order.domain.OrderRepository;
import com.fitory.order.domain.RefundPolicy;
import com.fitory.order.domain.RefundQuote;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 취소 신청, 미리보기, 철회(설계서 6장). 수량을 바꾸는 쪽은 모두 주문 행을 먼저 잠근다.
 * 같은 주문의 신청, 철회, 승인, 거절, 완료가 동시에 와도 하나씩 처리되고, 먼저 상태를 바꾼 쪽만 성공한다.
 */
@Service
public class CancellationService {

    private static final Logger log = LoggerFactory.getLogger(CancellationService.class);
    private static final int RECOVERY_BATCH = 50;

    static final List<CancellationStatus> IN_PROGRESS = List.of(CancellationStatus.REQUESTED, CancellationStatus.APPROVED);

    private final OrderRepository orders;
    private final OrderCancellationRepository cancellations;
    private final RefundPolicy refundPolicy;
    private final CancellationWorkflowStarter workflows;
    private final TransactionTemplate tx;
    private final Clock clock;
    private final OrderEventOutbox events;

    public CancellationService(OrderRepository orders, OrderCancellationRepository cancellations,
                               RefundPolicy refundPolicy, CancellationWorkflowStarter workflows,
                               TransactionTemplate tx, Clock clock, OrderEventOutbox events) {
        this.orders = orders;
        this.cancellations = cancellations;
        this.refundPolicy = refundPolicy;
        this.workflows = workflows;
        this.tx = tx;
        this.clock = clock;
        this.events = events;
    }

    /** 신청과 같은 검사와 계산만 한다. 저장하지 않고 잠그지 않는다. */
    @Transactional(readOnly = true)
    public RefundQuote preview(long memberId, long orderId, List<CancelLineInput> lines) {
        Order order = orders.findWithLinesByIdAndMemberId(orderId, memberId)
                .orElseThrow(() -> new ApiException(ErrorCode.ORDER_NOT_FOUND));
        return quote(order, validate(order, lines));
    }

    @Transactional
    public OrderCancellation request(long memberId, long orderId, CancelCommand command) {
        Order order = orders.findForUpdate(orderId)
                .filter(o -> o.getMemberId() == memberId)
                .orElseThrow(() -> new ApiException(ErrorCode.ORDER_NOT_FOUND));
        Map<Long, Integer> quantities = validate(order, command.lines());
        String detail = reasonDetail(command.reasonCode(), command.reasonDetail());
        RefundQuote quote = quote(order, quantities);
        List<CancellationLine> lines = quantities.entrySet().stream()
                .map(e -> new CancellationLine(e.getKey(), order.line(e.getKey()).orElseThrow().getVariantId(), e.getValue()))
                .toList();
        order.holdForCancellation(lines);
        try {
            return cancellations.saveAndFlush(OrderCancellation.request(orderId, memberId, lines,
                    command.reasonCode(), detail, quote, clock.instant()));
        } catch (DataIntegrityViolationException e) {
            // 주문 행 잠금이 먼저 막는다. 잠금을 거치지 않은 코드가 생겨도 부분 유일 인덱스가 막는다
            throw new ApiException(ErrorCode.CANCELLATION_IN_PROGRESS);
        }
    }

    @Transactional
    public OrderCancellation withdraw(long memberId, long orderId, long cancellationId) {
        Order order = orders.findForUpdate(orderId)
                .filter(o -> o.getMemberId() == memberId)
                .orElseThrow(() -> new ApiException(ErrorCode.CANCELLATION_NOT_FOUND));
        OrderCancellation cancellation = cancellations.findWithLinesById(cancellationId)
                .filter(c -> c.getOrderId() == orderId)
                .orElseThrow(() -> new ApiException(ErrorCode.CANCELLATION_NOT_FOUND));
        requireRequested(cancellation);
        cancellation.withdraw(clock.instant());
        order.releaseCancellationHold(cancellation.getLines());
        return cancellation;
    }

    /**
     * 취소 워크플로의 마지막 단계. 잡아 둔 수량을 취소 완료로 옮기고, 전부 취소됐으면 주문을 CANCELLED로 바꾼다.
     * 취소 완료 이벤트도 같은 트랜잭션에 남긴다.
     */
    @Transactional
    public void markCompleted(long cancellationId) {
        long orderId = cancellations.findOrderIdById(cancellationId).orElseThrow();
        Order order = orders.findForUpdate(orderId).orElseThrow();
        OrderCancellation cancellation = cancellations.findWithLinesById(cancellationId).orElseThrow();
        Instant now = clock.instant();
        if (cancellation.complete(now)) {
            order.completeCancellation(cancellation.getLines(), now);
            events.cancellationCompleted(cancellation);
        }
    }

    /** 승인을 커밋한 뒤 워크플로를 시작한다. 시작에 실패해도 승인은 성공이고, 복구 스케줄러가 다시 시작한다. */
    public OrderCancellation approve(long cancellationId) {
        OrderCancellation approved = tx.execute(status -> {
            OrderCancellation c = lockAndFind(cancellationId);
            requireRequested(c);
            c.approve(clock.instant());
            return c;
        });
        startWorkflow(approved);
        return approved;
    }

    @Transactional
    public OrderCancellation reject(long cancellationId, String reason) {
        OrderCancellation c = lockAndFind(cancellationId);
        requireRequested(c);
        c.reject(reason.trim(), clock.instant());
        orders.findForUpdate(c.getOrderId()).orElseThrow().releaseCancellationHold(c.getLines());
        return c;
    }

    public boolean startWorkflow(OrderCancellation cancellation) {
        try {
            workflows.start(cancellation);
            tx.executeWithoutResult(status -> cancellations.markWorkflowStarted(cancellation.getId(), clock.instant()));
            return true;
        } catch (RuntimeException e) {
            log.warn("취소 {}의 워크플로를 시작하지 못했습니다. 잠시 후 다시 시도합니다: {}", cancellation.getId(), e.getMessage());
            return false;
        }
    }

    /** 승인은 됐는데 워크플로를 시작하지 못한 취소를 다시 시작한다. */
    public int retryWorkflowStarts(Duration olderThan) {
        List<Long> ids = cancellations.findWorkflowNotStarted(clock.instant().minus(olderThan), Limit.of(RECOVERY_BATCH));
        int started = 0;
        for (long id : ids) {
            if (startWorkflow(cancellations.findWithLinesById(id).orElseThrow())) {
                started++;
            }
        }
        return started;
    }

    /** 주문 행을 잠근 뒤 취소 건을 읽는다. 잠그기 전에 읽으면 다른 트랜잭션이 바꾼 상태를 놓친다. */
    private OrderCancellation lockAndFind(long cancellationId) {
        long orderId = cancellations.findOrderIdById(cancellationId)
                .orElseThrow(() -> new ApiException(ErrorCode.CANCELLATION_NOT_FOUND));
        orders.findForUpdate(orderId).orElseThrow();
        return cancellations.findWithLinesById(cancellationId).orElseThrow();
    }

    static void requireRequested(OrderCancellation cancellation) {
        if (!cancellation.isRequested()) {
            throw new ApiException(ErrorCode.CANCELLATION_ALREADY_DECIDED);
        }
    }

    private RefundQuote quote(Order order, Map<Long, Integer> quantities) {
        return refundPolicy.quote(order, quantities, cancellations.sumCompletedRefunds(order.getId()));
    }

    /** 설계서 6.1의 검사. 줄 번호 → 수량(요청 순서). */
    private Map<Long, Integer> validate(Order order, List<CancelLineInput> lines) {
        if (!order.acceptsCancellation()) {
            throw new ApiException(ErrorCode.ORDER_NOT_CANCELLABLE);
        }
        if (cancellations.existsByOrderIdAndStatusIn(order.getId(), IN_PROGRESS)) {
            throw new ApiException(ErrorCode.CANCELLATION_IN_PROGRESS);
        }
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (CancelLineInput line : lines) {
            if (quantities.putIfAbsent(line.orderLineId(), line.quantity()) != null) {
                throw ApiException.field(ErrorCode.INVALID_INPUT, "lines", "같은 상품이 두 번 들어 있습니다.");
            }
            if (order.line(line.orderLineId()).isEmpty()) {
                throw ApiException.field(ErrorCode.INVALID_INPUT, "lines", "주문에 없는 상품입니다.");
            }
        }
        for (CancelLineInput line : lines) {
            OrderLine orderLine = order.line(line.orderLineId()).orElseThrow();
            if (line.quantity() < 1 || line.quantity() > orderLine.cancellableQuantity()) {
                throw new ApiException(ErrorCode.CANCEL_QUANTITY_EXCEEDED);
            }
        }
        return quantities;
    }

    /** 기타일 때만 내용을 받는다. 다른 사유의 내용은 저장하지 않는다. */
    private static String reasonDetail(CancelReason reason, String detail) {
        if (reason != CancelReason.OTHER) {
            return null;
        }
        if (detail == null || detail.isBlank()) {
            throw ApiException.field(ErrorCode.INVALID_INPUT, "reasonDetail", "취소 사유를 입력해 주세요.");
        }
        return detail.trim();
    }
}
