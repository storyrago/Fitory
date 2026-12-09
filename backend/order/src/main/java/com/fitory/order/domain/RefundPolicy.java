package com.fitory.order.domain;

import java.util.Map;

/**
 * 환불액을 계산하는 유일한 곳(설계서 4장). 환불액 = 지금까지 받은 돈 − 취소 후 받아야 할 돈.
 * 나눠서 취소해도 환불액의 합은 결제액과 같다. 음수면 0이고, 덜 돌려준 돈은 받은 돈에 남아 나중에 돌려준다.
 */
public class RefundPolicy {

    private final ShippingFeePolicy shipping;

    public RefundPolicy(ShippingFeePolicy shipping) {
        this.shipping = shipping;
    }

    /** cancelQuantities의 키는 줄 번호. 수량 검사는 부르는 쪽이 먼저 한다. */
    public RefundQuote quote(Order order, Map<Long, Integer> cancelQuantities, long refundedSoFar) {
        long received = order.getTotalAmount() - refundedSoFar;
        int before = 0;
        int cancelItems = 0;
        for (OrderLine line : order.getLines()) {
            before += OrderLine.lineAmount(line.getUnitPrice(), line.remainingQuantity());
            cancelItems += OrderLine.lineAmount(line.getUnitPrice(), cancelQuantities.getOrDefault(line.getId(), 0));
        }
        int after = before - cancelItems;
        int feeAfter = shipping.feeFor(after);
        long due = after == 0 ? 0 : after + (feeAfter > 0 ? feeAfter : order.getShippingFee());
        // 무료배송이던 주문이 이번 취소로 처음 기준 아래로 내려갔다
        boolean deducted = after > 0 && order.getShippingFee() == 0 && shipping.feeFor(before) == 0 && feeAfter > 0;
        return new RefundQuote(cancelItems, (int) Math.max(0, received - due), deducted);
    }
}
