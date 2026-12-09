package com.fitory.order.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.order.domain.Order;
import com.fitory.order.domain.OrderLine;
import com.fitory.order.domain.OrderRepository;
import com.fitory.order.domain.OrderStatus;
import com.fitory.order.domain.ShippingAddress;
import com.fitory.order.domain.ShippingFeePolicy;
import com.fitory.order.support.IntegrationTest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

class OrderSchemaTest extends IntegrationTest {

    @Autowired
    OrderRepository orders;

    private void insertOrder(UUID requestId, String status, String failureReason,
                             int itemsAmount, int shippingFee, int totalAmount) {
        jdbc.sql("""
                INSERT INTO orders (request_id, member_id, status, failure_reason, items_amount, shipping_fee,
                                    total_amount, from_cart, workflow_started, recipient, phone, zipcode,
                                    address1, address2, created_at, updated_at)
                VALUES (?, 1, ?, ?, ?, ?, ?, false, false, '홍길동', '01012345678', '04524',
                        '서울시 중구', NULL, now(), now())""")
                .params(requestId, status, failureReason, itemsAmount, shippingFee, totalAmount)
                .update();
    }

    private void insertCartItem(long memberId, long variantId, int quantity) {
        jdbc.sql("""
                INSERT INTO cart_items (member_id, variant_id, quantity, created_at, updated_at)
                VALUES (?, ?, ?, now(), now())""")
                .params(memberId, variantId, quantity).update();
    }

    @Test
    void 결제_금액은_품목_금액과_배송비의_합이어야_한다() {
        insertOrder(UUID.randomUUID(), "PROCESSING", null, 29000, 3000, 32000);
        assertThatThrownBy(() -> insertOrder(UUID.randomUUID(), "PROCESSING", null, 29000, 3000, 30000))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 실패_사유는_실패한_주문에만_있다() {
        assertThatThrownBy(() -> insertOrder(UUID.randomUUID(), "FAILED", null, 29000, 3000, 32000))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insertOrder(UUID.randomUUID(), "PROCESSING", "TIMEOUT", 29000, 3000, 32000))
                .isInstanceOf(DataIntegrityViolationException.class);
        insertOrder(UUID.randomUUID(), "FAILED", "TIMEOUT", 29000, 3000, 32000);
    }

    @Test
    void 같은_요청_번호의_주문은_두_번_저장할_수_없다() {
        UUID requestId = UUID.randomUUID();
        insertOrder(requestId, "PROCESSING", null, 29000, 3000, 32000);
        assertThatThrownBy(() -> insertOrder(requestId, "PROCESSING", null, 29000, 3000, 32000))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 장바구니는_회원과_옵션마다_한_줄이고_수량은_10까지다() {
        insertCartItem(1, 101, 2);
        assertThatThrownBy(() -> insertCartItem(1, 101, 3)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insertCartItem(1, 102, 11)).isInstanceOf(DataIntegrityViolationException.class);
        insertCartItem(2, 101, 10);
    }

    @Test
    void 저장한_주문을_품목과_함께_다시_읽는다() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        UUID requestId = UUID.randomUUID();
        Order placed = Order.place(requestId, 1,
                List.of(new OrderLine(11, 101, "브랜드A", "셔츠", "M", "/images/products/11.svg", 15000, 2),
                        new OrderLine(12, 102, "브랜드B", "바지", "L", null, 9000, 1)),
                new ShippingFeePolicy(50000, 3000),
                new ShippingAddress("홍길동", "01012345678", "04524", "서울시 중구 세종대로 1", "101호"),
                true, now);
        long id = orders.save(placed).getId();

        Order found = orders.findWithLinesById(id).orElseThrow();

        assertThat(found.getRequestId()).isEqualTo(requestId);
        assertThat(found.getMemberId()).isEqualTo(1L);
        assertThat(found.getStatus()).isEqualTo(OrderStatus.PROCESSING);
        assertThat(found.getItemsAmount()).isEqualTo(39000);
        assertThat(found.getShippingFee()).isEqualTo(3000);
        assertThat(found.getTotalAmount()).isEqualTo(42000);
        assertThat(found.isFromCart()).isTrue();
        assertThat(found.isWorkflowStarted()).isFalse();
        assertThat(found.getRecipient()).isEqualTo("홍길동");
        assertThat(found.getPhone()).isEqualTo("01012345678");
        assertThat(found.getZipcode()).isEqualTo("04524");
        assertThat(found.getAddress1()).isEqualTo("서울시 중구 세종대로 1");
        assertThat(found.getAddress2()).isEqualTo("101호");
        assertThat(found.getCreatedAt()).isEqualTo(now);
        assertThat(found.getLines()).hasSize(2);
        OrderLine first = found.getLines().getFirst();
        assertThat(first.getProductId()).isEqualTo(11L);
        assertThat(first.getVariantId()).isEqualTo(101L);
        assertThat(first.getBrandName()).isEqualTo("브랜드A");
        assertThat(first.getProductName()).isEqualTo("셔츠");
        assertThat(first.getSizeLabel()).isEqualTo("M");
        assertThat(first.getImagePath()).isEqualTo("/images/products/11.svg");
        assertThat(first.getUnitPrice()).isEqualTo(15000);
        assertThat(first.getQuantity()).isEqualTo(2);
        assertThat(found.getLines().get(1).getImagePath()).isNull();
    }

    private void insertCancellation(long orderId, String status, String reasonCode, String reasonDetail,
                                    String rejectReason) {
        jdbc.sql("""
                INSERT INTO order_cancellations (order_id, member_id, status, reason_code, reason_detail,
                                                 refund_amount, shipping_fee_deducted, reject_reason,
                                                 workflow_started, requested_at, created_at, updated_at)
                VALUES (?, 1, ?, ?, ?, 10000, false, ?, false, now(), now(), now())""")
                .params(orderId, status, reasonCode, reasonDetail, rejectReason).update();
    }

    @Test
    void T1_한_주문에_진행_중인_취소는_하나뿐이다() {
        long orderId = insertConfirmedOrder(1, new LineSpec(101, 10000, 2));
        insertCancellation(orderId, "REQUESTED", "CHANGED_MIND", null, null);

        assertThatThrownBy(() -> insertCancellation(orderId, "REQUESTED", "CHANGED_MIND", null, null))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insertCancellation(orderId, "APPROVED", "CHANGED_MIND", null, null))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void T2_끝난_취소는_진행_중인_취소와_함께_있을_수_있다() {
        long orderId = insertConfirmedOrder(1, new LineSpec(101, 10000, 2));
        insertCancellation(orderId, "REQUESTED", "CHANGED_MIND", null, null);
        insertCancellation(orderId, "COMPLETED", "CHANGED_MIND", null, null);
        insertCancellation(orderId, "REJECTED", "CHANGED_MIND", null, "재고 이동 중");

        assertThat(jdbc.sql("SELECT count(*) FROM order_cancellations").query(Long.class).single()).isEqualTo(3);
    }

    @Test
    void T3_취소한_수량과_신청한_수량의_합은_주문_수량을_넘을_수_없다() {
        long orderId = insertConfirmedOrder(1, new LineSpec(101, 10000, 1));
        long lineId = lineIds(orderId).getFirst();

        assertThatThrownBy(() -> jdbc.sql("""
                UPDATE order_lines SET cancelled_quantity = 1, cancel_requested_quantity = 1 WHERE id = ?""")
                .param(lineId).update())
                .isInstanceOf(DataIntegrityViolationException.class);
        jdbc.sql("UPDATE order_lines SET cancelled_quantity = 1 WHERE id = ?").param(lineId).update();
    }

    @Test
    void T4_기타_사유만_상세_사유가_있다() {
        long orderId = insertConfirmedOrder(1, new LineSpec(101, 10000, 2));

        assertThatThrownBy(() -> insertCancellation(orderId, "REQUESTED", "OTHER", null, null))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insertCancellation(orderId, "REQUESTED", "CHANGED_MIND", "마음이 바뀜", null))
                .isInstanceOf(DataIntegrityViolationException.class);
        insertCancellation(orderId, "REQUESTED", "OTHER", "선물용이었는데 취소", null);
    }

    @Test
    void T5_주문은_취소_상태가_될_수_있다() {
        long orderId = insertConfirmedOrder(1, new LineSpec(101, 10000, 2));

        jdbc.sql("UPDATE orders SET status = 'CANCELLED' WHERE id = ?").param(orderId).update();

        assertThat(orders.findById(orderId).orElseThrow().getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }
}
