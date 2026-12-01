package com.fitory.order.application;

import com.fitory.order.domain.Order;
import com.fitory.order.domain.OrderRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class OrderQueryService {

    public static final int PAGE_SIZE = 10;

    private final OrderRepository orders;

    public OrderQueryService(OrderRepository orders) {
        this.orders = orders;
    }

    /** 품목까지 읽어 돌려준다. 남의 주문은 없는 것과 같다. */
    public Order detail(long memberId, long orderId) {
        return orders.findWithLinesByIdAndMemberId(orderId, memberId)
                .orElseThrow(() -> new ApiException(ErrorCode.ORDER_NOT_FOUND));
    }

    /** 품목은 지연 로딩이 묶어서 읽는다(default_batch_fetch_size). 트랜잭션 안에서 요약으로 옮겨 담는다. */
    public OrderPage page(long memberId, String page) {
        int p = parsePage(page);
        Page<Order> found = orders.findByMemberIdOrderByCreatedAtDescIdDesc(memberId, PageRequest.of(p - 1, PAGE_SIZE));
        return new OrderPage(found.getContent().stream()
                .map(o -> new OrderSummary(o.getId(), o.getStatus(), o.getFailureReason(), o.getTotalAmount(),
                        o.getCreatedAt(), o.getLines().getFirst().getProductName(), o.getLines().size()))
                .toList(), found.getTotalElements(), found.getTotalPages(), p);
    }

    private static int parsePage(String page) {
        if (page == null) {
            return 1;
        }
        try {
            int p = Integer.parseInt(page);
            if (p >= 1) {
                return p;
            }
        } catch (NumberFormatException ignored) {
            // 아래에서 같은 오류로 응답한다
        }
        throw ApiException.field(ErrorCode.INVALID_INPUT, "page", "페이지는 1 이상의 숫자여야 합니다.");
    }
}
