package com.fitory.order.application;

import com.fitory.order.domain.CancellationStatus;
import com.fitory.order.domain.OrderCancellation;
import com.fitory.order.domain.OrderCancellationRepository;
import com.fitory.order.domain.OrderLine;
import com.fitory.order.domain.OrderRepository;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 관리자 화면의 취소 목록. 회원으로 거르지 않고 모든 취소를 본다. */
@Service
@Transactional(readOnly = true)
public class AdminCancellationQueryService {

    public static final int PAGE_SIZE = 20;

    private final OrderCancellationRepository cancellations;
    private final OrderRepository orders;

    public AdminCancellationQueryService(OrderCancellationRepository cancellations, OrderRepository orders) {
        this.cancellations = cancellations;
        this.orders = orders;
    }

    public AdminCancellationPage page(String status, String page) {
        int p = Pages.parse(page);
        Pageable pageable = PageRequest.of(p - 1, PAGE_SIZE, Sort.by("requestedAt", "id"));
        Page<OrderCancellation> found = status == null || status.isBlank()
                ? cancellations.findAll(pageable)
                : cancellations.findByStatus(parseStatus(status), pageable);
        return new AdminCancellationPage(toItems(found.getContent()), found.getTotalElements(), found.getTotalPages(), p);
    }

    public AdminCancellationItem item(long cancellationId) {
        OrderCancellation c = cancellations.findWithLinesById(cancellationId)
                .orElseThrow(() -> new ApiException(ErrorCode.CANCELLATION_NOT_FOUND));
        return toItems(List.of(c)).getFirst();
    }

    /** 줄 이름과 단가는 주문 품목에서 가져온다. 주문들을 한 번에 읽는다. */
    private List<AdminCancellationItem> toItems(List<OrderCancellation> found) {
        Map<Long, OrderLine> lines = orders.findWithLinesByIdIn(found.stream().map(OrderCancellation::getOrderId).toList())
                .stream().flatMap(o -> o.getLines().stream())
                .collect(Collectors.toMap(OrderLine::getId, Function.identity()));
        return found.stream().map(c -> new AdminCancellationItem(c.getId(), c.getOrderId(), c.getMemberId(),
                c.getStatus(), c.getReasonCode(), c.getReasonDetail(), c.getRefundAmount(), c.isShippingFeeDeducted(),
                c.getRejectReason(), c.getRequestedAt(), c.getDecidedAt(), c.getCompletedAt(),
                c.getLines().stream().map(l -> {
                    OrderLine ol = lines.get(l.getOrderLineId());
                    return new AdminCancellationLine(l.getOrderLineId(), ol.getProductName(), ol.getSizeLabel(),
                            ol.getUnitPrice(), l.getQuantity());
                }).toList())).toList();
    }

    private static CancellationStatus parseStatus(String status) {
        try {
            return CancellationStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            throw ApiException.field(ErrorCode.INVALID_INPUT, "status", "취소 상태 값이 올바르지 않습니다.");
        }
    }
}
