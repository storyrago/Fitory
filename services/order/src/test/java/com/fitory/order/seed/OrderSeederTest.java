package com.fitory.order.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.order.application.ProductCatalog;
import com.fitory.order.support.IntegrationTest;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 설계서 11장. 여러 벌 구매 회원의 확정 주문과 그 이벤트를 넣는다. */
class OrderSeederTest extends IntegrationTest {

    private static final String DEMO_EMAIL = "demo-multi@fitory.com";
    private static final long MEMBER = 77;

    private final JsonMapper mapper = new JsonMapper();

    @Autowired
    ProductCatalog productCatalog;

    @Autowired
    OrderSeedWriter writer;

    private FakeSeedSource source;

    @BeforeEach
    void setUp() {
        source = new FakeSeedSource();
    }

    private OrderSeeder seeder() {
        return new OrderSeeder(source, productCatalog, writer, DEMO_EMAIL, Duration.ofMillis(10), Duration.ofSeconds(1));
    }

    /** 모든 품목에 501부터 옵션 번호를 붙이고 catalog에도 넣는다. */
    private void givenAllVariants() {
        long next = 501;
        for (OrderSeeder.DemoOrder order : OrderSeeder.DEMO_ORDERS) {
            for (OrderSeeder.Pick pick : order.picks()) {
                source.variant(pick.subType(), pick.fit(), next);
                catalog.put(variantInfo(next, 20000, "ON_SALE", "AVAILABLE"));
                next++;
            }
        }
    }

    private int count(String sql) {
        return jdbc.sql(sql).query(Integer.class).single();
    }

    @Test
    void D1_여러_벌_구매_회원의_확정_주문과_확정_이벤트를_넣는다() {
        source.member(DEMO_EMAIL, MEMBER);
        givenAllVariants();

        assertThat(seeder().seedOnce()).isTrue();

        assertThat(count("SELECT count(*) FROM orders WHERE member_id = 77")).isEqualTo(8);
        assertThat(count("SELECT count(*) FROM orders WHERE status = 'CONFIRMED' AND workflow_started AND NOT from_cart"))
                .isEqualTo(8);
        assertThat(jdbc.sql("SELECT min(created_at) FROM orders").query(OffsetDateTime.class).single().toInstant())
                .isEqualTo(Instant.parse("2026-03-02T01:00:00Z"));
        assertThat(count("SELECT count(*) FROM order_lines")).isEqualTo(9);
        assertThat(count("SELECT count(*) FROM order_lines WHERE quantity = 2")).isEqualTo(1);

        List<Map<String, Object>> events = jdbc.sql(
                "SELECT aggregate_id, type, payload::text AS payload, published_at FROM order_outbox").query().listOfRows();
        assertThat(events).hasSize(8);
        for (Map<String, Object> e : events) {
            assertThat(e.get("type")).isEqualTo("ORDER_CONFIRMED");
            assertThat(e.get("published_at")).isNull();
            JsonNode p = mapper.readTree((String) e.get("payload"));
            assertThat(p.get("memberId").asLong()).isEqualTo(MEMBER);
            int lines = jdbc.sql("SELECT count(*) FROM order_lines WHERE order_id = ?")
                    .param(e.get("aggregate_id")).query(Integer.class).single();
            assertThat(p.get("lines").size()).isEqualTo(lines);
        }
        assertThat(Set.copyOf(source.requestedCategories)).containsExactlyInAnyOrder("TOP", "BOTTOM", "OUTER");
    }

    @Test
    void D2_두_번_실행해도_한_번만_넣는다() {
        source.member(DEMO_EMAIL, MEMBER);
        givenAllVariants();
        seeder().seedOnce();

        assertThat(seeder().seedOnce()).isTrue();

        assertThat(count("SELECT count(*) FROM orders")).isEqualTo(8);
        assertThat(count("SELECT count(*) FROM order_outbox")).isEqualTo(8);
    }

    @Test
    void D3_시연_회원이_아직_없으면_넣지_않는다() {
        givenAllVariants();

        assertThat(seeder().seedOnce()).isFalse();

        assertThat(count("SELECT count(*) FROM orders")).isZero();
        assertThat(count("SELECT count(*) FROM order_outbox")).isZero();
    }

    @Test
    void D4_상품_시드가_아직_끝나지_않았으면_넣지_않는다() {
        source.member(DEMO_EMAIL, MEMBER);
        givenAllVariants();
        source.productsNotReady();

        assertThat(seeder().seedOnce()).isFalse();

        assertThat(count("SELECT count(*) FROM orders")).isZero();
        assertThat(count("SELECT count(*) FROM order_outbox")).isZero();
    }

    @Test
    void D5_옵션_정보를_받지_못하면_넣지_않는다() {
        source.member(DEMO_EMAIL, MEMBER);
        givenAllVariants();
        catalog.remove(501);

        assertThat(seeder().seedOnce()).isFalse();

        assertThat(count("SELECT count(*) FROM orders")).isZero();
    }

    @Test
    void D6_시연_주문은_세_카테고리와_여러_핏과_셔츠를_섞는다() {
        List<OrderSeeder.Pick> picks = OrderSeeder.DEMO_ORDERS.stream()
                .flatMap(o -> o.picks().stream()).toList();

        assertThat(picks.stream().map(OrderSeeder.Pick::category).collect(Collectors.toSet()))
                .containsExactlyInAnyOrder("TOP", "BOTTOM", "OUTER");
        assertThat(picks.stream().map(OrderSeeder.Pick::fit).collect(Collectors.toSet())).hasSizeGreaterThanOrEqualTo(3);
        assertThat(picks).extracting(OrderSeeder.Pick::subType).contains("SHIRT");
        assertThat(OrderSeeder.DEMO_ORDERS).extracting(OrderSeeder.DemoOrder::no)
                .containsExactly(1, 2, 3, 4, 5, 6, 7, 8);
    }

    private int seededOrders(int no) {
        return jdbc.sql("SELECT count(*) FROM orders WHERE request_id = ?")
                .param(OrderSeeder.requestId(no)).query(Integer.class).single();
    }

    @Test
    void D7_의도한_사이즈가_있는_상품이_없는_주문은_건너뛰고_나머지만_넣는다() {
        source.member(DEMO_EMAIL, MEMBER);
        givenAllVariants();
        // 7번 주문의 슬랙스는 의도한 사이즈가 있는 상품이 없다. 다른 사이즈로 대체하지 않는다
        source.removeVariant("SLACKS", "SLIM");

        assertThat(seeder().seedOnce()).isTrue();

        assertThat(count("SELECT count(*) FROM orders")).isEqualTo(7);
        assertThat(count("SELECT count(*) FROM order_outbox")).isEqualTo(7);
        assertThat(seededOrders(7)).isZero();
        assertThat(seededOrders(8)).isEqualTo(1);
        // 건너뛴 주문이 있어도 날짜는 주문 번호대로다
        assertThat(jdbc.sql("SELECT created_at FROM orders WHERE request_id = ?").param(OrderSeeder.requestId(8))
                .query(OffsetDateTime.class).single().toInstant())
                .isEqualTo(Instant.parse("2026-03-02T01:00:00Z").plus(Duration.ofDays(140)));
    }

    @Test
    void D8_품목_하나라도_상품이_없으면_그_주문_전체를_건너뛴다() {
        source.member(DEMO_EMAIL, MEMBER);
        givenAllVariants();
        // 6번 주문은 데님과 트레이닝 팬츠 두 품목이다
        source.removeVariant("DENIM", "REGULAR");

        assertThat(seeder().seedOnce()).isTrue();

        assertThat(count("SELECT count(*) FROM orders")).isEqualTo(7);
        assertThat(seededOrders(6)).isZero();
        assertThat(count("SELECT count(*) FROM order_lines")).isEqualTo(7);
    }

    @Test
    void D9_첫_주문을_건너뛴_뒤_다시_실행해도_한_번만_넣는다() {
        source.member(DEMO_EMAIL, MEMBER);
        givenAllVariants();
        source.removeVariant("SHORT_SLEEVE_TEE", "REGULAR");
        seeder().seedOnce();

        assertThat(seeder().seedOnce()).isTrue();

        assertThat(count("SELECT count(*) FROM orders")).isEqualTo(7);
        assertThat(count("SELECT count(*) FROM order_outbox")).isEqualTo(7);
    }

    @Test
    void D10_시연_바지_두_벌_이상은_같은_실루엣을_원하고_상의와_아우터는_실루엣이_없다() {
        List<OrderSeeder.Pick> picks = OrderSeeder.DEMO_ORDERS.stream()
                .flatMap(o -> o.picks().stream()).toList();
        Map<String, Long> bottomsBySilhouette = picks.stream()
                .filter(p -> p.category().equals("BOTTOM") && p.silhouette() != null)
                .collect(Collectors.groupingBy(OrderSeeder.Pick::silhouette, Collectors.counting()));

        assertThat(bottomsBySilhouette.values()).anyMatch(count -> count >= 2);
        assertThat(picks).filteredOn(p -> !p.category().equals("BOTTOM"))
                .allMatch(p -> p.silhouette() == null);
    }
}
