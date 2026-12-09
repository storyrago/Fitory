package com.fitory.order.support;

import com.fitory.order.application.VariantInfo;
import com.fitory.order.domain.ShippingAddress;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

// Temporal 서버 없이 테스트용 서버를 프로세스 안에 띄운다.
// 워크플로 재시작, 아웃박스 발행과 정리 스케줄러는 테스트가 직접 부르므로 테스트 중에는 돌지 않게 간격을 길게 둔다
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.temporal.test-server.enabled=true", "fitory.saga.recovery-delay=1h",
                "fitory.outbox.publish-delay=1h", "fitory.outbox.cleanup-delay=1h"})
@Import({TestcontainersConfiguration.class, FakeBeans.class})
public abstract class IntegrationTest {

    @Autowired
    protected JdbcClient jdbc;

    @Value("${local.server.port}")
    private int port;

    @Autowired
    protected FakeProductCatalog catalog;

    @Autowired
    protected FakeAddressBook addressBook;

    @Autowired
    protected FakeOrderWorkflowStarter starter;

    @Autowired
    protected FakeCancellationWorkflowStarter cancellationStarter;

    @Autowired
    protected FakeParticipants.Stock fakeStock;

    @Autowired
    protected FakeParticipants.Payment fakePayment;

    private static final AtomicLong ORDER_ID_BLOCK = new AtomicLong();

    protected TestClient client;

    @BeforeEach
    void setUpBase() {
        jdbc.sql("TRUNCATE order_outbox, order_cancellation_lines, order_cancellations, order_lines, orders, cart_items RESTART IDENTITY").update();
        catalog.reset();
        addressBook.reset();
        starter.reset();
        cancellationStarter.reset();
        fakeStock.reset();
        fakePayment.reset();
        client = newClient();
    }

    protected TestClient newClient() {
        return new TestClient(port);
    }

    /** 상품 번호는 옵션 번호 × 10, 브랜드명은 "브랜드{옵션}", 상품명은 "상품{옵션}", 사이즈는 M. */
    protected static VariantInfo variantInfo(long variantId, int salePrice, String productStatus, String stockStatus) {
        Integer remaining = switch (stockStatus) {
            case "SOLD_OUT" -> 0;
            case "LOW" -> 3;
            default -> null;
        };
        return new VariantInfo(variantId, variantId * 10, "브랜드" + variantId, "상품" + variantId, "M",
                "/images/products/" + variantId * 10 + "/main.svg", salePrice, productStatus, stockStatus, remaining);
    }

    protected static final ShippingAddress HOME =
            new ShippingAddress("홍길동", "01012345678", "04524", "서울시 중구 세종대로 110", "101호");

    /**
     * 주문 테스트의 기본 데이터. 옵션 101(20000, 재고 있음), 102(9000, 재고 있음), 103(15000, 품절),
     * 104(30000, 판매 중지). 회원 1의 배송지 7.
     */
    protected void givenOrderFixtures() {
        catalog.put(variantInfo(101, 20000, "ON_SALE", "AVAILABLE"));
        catalog.put(variantInfo(102, 9000, "ON_SALE", "AVAILABLE"));
        catalog.put(variantInfo(103, 15000, "ON_SALE", "SOLD_OUT"));
        catalog.put(variantInfo(104, 30000, "STOPPED", "AVAILABLE"));
        addressBook.put(1, 7, HOME);
    }

    /** 이 회원으로 로그인한 상태의 클라이언트. */
    protected TestClient clientFor(long memberId) {
        TestClient c = newClient();
        c.cookie(TestKeys.cookieFor(memberId));
        return c;
    }

    /**
     * 실제 워크플로를 시작하는 테스트에서 부른다. 테스트 서버는 컨텍스트가 살아 있는 동안 워크플로 번호(place-order-{주문 번호})를
     * 기억하고 같은 번호의 시작을 거절한다. TRUNCATE가 주문 번호를 1로 되돌리므로 앞선 테스트와 겹치지 않는 번호부터 쓰게 한다.
     */
    protected void useFreshOrderIds() {
        long start = 1_000_000 + ORDER_ID_BLOCK.incrementAndGet() * 1_000;
        jdbc.sql("ALTER TABLE orders ALTER COLUMN id RESTART WITH " + start).update();
    }

    /** useFreshOrderIds와 같은 이유로 취소 번호(cancel-{취소 번호})도 앞선 테스트와 겹치지 않게 한다. */
    protected void useFreshCancellationIds() {
        long start = 1_000_000 + ORDER_ID_BLOCK.incrementAndGet() * 1_000;
        jdbc.sql("ALTER TABLE order_cancellations ALTER COLUMN id RESTART WITH " + start).update();
    }

    /** 관리자로 로그인한 상태의 클라이언트. */
    protected TestClient adminClient() {
        TestClient c = newClient();
        c.cookie(TestKeys.adminCookieFor(9));
        return c;
    }

    /**
     * 주문을 DB에 직접 넣는다. 품목은 옵션마다 10000원 1개, 배송비 3000원. 실패 상태는 넣지 않는다.
     * status는 PROCESSING 또는 CONFIRMED.
     */
    protected long insertOrder(long memberId, String status, boolean fromCart, boolean workflowStarted,
                               Instant createdAt, long... variantIds) {
        int itemsAmount = 10000 * variantIds.length;
        long orderId = jdbc.sql("""
                INSERT INTO orders (request_id, member_id, status, items_amount, shipping_fee, total_amount,
                                    from_cart, workflow_started, recipient, phone, zipcode, address1, address2,
                                    created_at, updated_at)
                VALUES (?, ?, ?, ?, 3000, ?, ?, ?, '홍길동', '01012345678', '04524', '서울시 중구 세종대로 110', '101호', ?, ?)
                RETURNING id""")
                .params(UUID.randomUUID(), memberId, status, itemsAmount, itemsAmount + 3000, fromCart,
                        workflowStarted, Timestamp.from(createdAt), Timestamp.from(createdAt))
                .query(Long.class).single();
        for (long v : variantIds) {
            jdbc.sql("""
                    INSERT INTO order_lines (order_id, product_id, variant_id, brand_name, product_name, size_label,
                                             image_path, unit_price, quantity)
                    VALUES (?, ?, ?, ?, ?, 'M', ?, 10000, 1)""")
                    .params(orderId, v * 10, v, "브랜드" + v, "상품" + v, "/images/products/" + v * 10 + "/main.svg")
                    .update();
        }
        return orderId;
    }

    /** 품목 한 줄. 상품 번호는 옵션 × 10. */
    public record LineSpec(long variantId, int unitPrice, int quantity) {}

    /** 확정된 주문을 넣는다. 배송비는 ShippingFeePolicy(50000, 3000)와 같은 규칙으로 계산한다. 줄 번호는 lineIds로 읽는다. */
    protected long insertConfirmedOrder(long memberId, LineSpec... lines) {
        int items = java.util.Arrays.stream(lines).mapToInt(l -> l.unitPrice() * l.quantity()).sum();
        int fee = items >= 50000 ? 0 : 3000;
        long orderId = jdbc.sql("""
                INSERT INTO orders (request_id, member_id, status, items_amount, shipping_fee, total_amount,
                                    from_cart, workflow_started, recipient, phone, zipcode, address1, address2,
                                    created_at, updated_at)
                VALUES (?, ?, 'CONFIRMED', ?, ?, ?, false, true, '홍길동', '01012345678', '04524',
                        '서울시 중구 세종대로 110', '101호', now(), now())
                RETURNING id""")
                .params(UUID.randomUUID(), memberId, items, fee, items + fee)
                .query(Long.class).single();
        for (LineSpec l : lines) {
            jdbc.sql("""
                    INSERT INTO order_lines (order_id, product_id, variant_id, brand_name, product_name, size_label,
                                             image_path, unit_price, quantity)
                    VALUES (?, ?, ?, ?, ?, 'M', ?, ?, ?)""")
                    .params(orderId, l.variantId() * 10, l.variantId(), "브랜드" + l.variantId(), "상품" + l.variantId(),
                            "/images/products/" + l.variantId() * 10 + "/main.svg", l.unitPrice(), l.quantity())
                    .update();
        }
        return orderId;
    }

    /** 주문의 줄 번호. 넣은 순서대로. */
    protected List<Long> lineIds(long orderId) {
        return jdbc.sql("SELECT id FROM order_lines WHERE order_id = ? ORDER BY id").param(orderId).query(Long.class).list();
    }

    protected void cartItem(long memberId, long variantId) {
        jdbc.sql("""
                INSERT INTO cart_items (member_id, variant_id, quantity, created_at, updated_at)
                VALUES (?, ?, 1, now(), now())""")
                .params(memberId, variantId).update();
    }

    /** 이 회원의 장바구니에 담긴 옵션 번호. 작은 번호부터. */
    protected List<Long> cartVariants(long memberId) {
        return jdbc.sql("SELECT variant_id FROM cart_items WHERE member_id = ? ORDER BY variant_id")
                .param(memberId).query(Long.class).list();
    }
}
