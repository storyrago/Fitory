package com.fitory.order.seed;

import com.fitory.order.application.ProductCatalog;
import com.fitory.order.application.VariantInfo;
import com.fitory.order.domain.OrderLine;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 개발 환경에서 "여러 벌 구매" 시연 회원의 확정 주문과 확정 이벤트를 넣는다(설계서 11장).
 * size는 이 이벤트를 실제로 받아 기준 옷을 만든다. member와 product의 시드가 끝나야 번호를 찾을 수 있으므로
 * 기동을 막지 않고 따로 다시 시도한다. 4단계가 끝나면 DB 덤프로 대체하고 seed 패키지를 삭제한다.
 */
@Component
@Profile("dev")
public class OrderSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(OrderSeeder.class);

    /** silhouette는 바지에서 바라는 실루엣이다. 그 실루엣의 상품이 없으면 다른 실루엣을 쓴다. null이면 가리지 않는다. */
    record Pick(String category, String subType, String fit, String silhouette, List<String> labels, int quantity) {

        Pick(String category, String subType, String fit, List<String> labels, int quantity) {
            this(category, subType, fit, null, labels, quantity);
        }
    }

    record DemoOrder(int no, List<Pick> picks) {}

    static final List<DemoOrder> DEMO_ORDERS = List.of(
            new DemoOrder(1, List.of(new Pick("TOP", "SHORT_SLEEVE_TEE", "REGULAR", List.of("L"), 1))),
            // 같은 반팔티를 오버핏으로 한 사이즈 작게. 핏 보정이 시연에서 드러난다
            new DemoOrder(2, List.of(new Pick("TOP", "SHORT_SLEEVE_TEE", "OVER", List.of("M"), 2))),
            new DemoOrder(3, List.of(new Pick("TOP", "SWEATSHIRT", "REGULAR", List.of("L"), 1))),
            // 셔츠 보정(6.3)
            new DemoOrder(4, List.of(new Pick("TOP", "SHIRT", "REGULAR", List.of("L", "100"), 1))),
            new DemoOrder(5, List.of(new Pick("TOP", "KNIT", "SEMI_OVER", List.of("L"), 1))),
            // 데님과 슬랙스는 같은 실루엣으로 맞춘다. 실루엣이 다른 바지끼리는 밑단과 허벅지를 비교하지 못한다
            new DemoOrder(6, List.of(
                    new Pick("BOTTOM", "DENIM", "REGULAR", "STRAIGHT", List.of("32", "L"), 1),
                    new Pick("BOTTOM", "TRAINING_PANTS", "REGULAR", List.of("L", "32"), 1))),
            new DemoOrder(7, List.of(new Pick("BOTTOM", "SLACKS", "SLIM", "STRAIGHT", List.of("32", "L"), 1))),
            // 아우터는 평소 사이즈를 쓰지 않으므로 구매 기록이 있어야 추천된다(6.1)
            new DemoOrder(8, List.of(new Pick("OUTER", "JACKET", "REGULAR", List.of("L", "100"), 1))));

    private static final Instant FIRST_PURCHASE = Instant.parse("2026-03-02T01:00:00Z");
    private static final Duration PURCHASE_INTERVAL = Duration.ofDays(20);
    private static final Duration CONFIRM_DELAY = Duration.ofMinutes(2);

    private final SeedSource source;
    private final ProductCatalog catalog;
    private final OrderSeedWriter writer;
    private final String demoEmail;
    private final Duration retryInterval;
    private final Duration waitTimeout;

    public OrderSeeder(SeedSource source, ProductCatalog catalog, OrderSeedWriter writer,
                       @Value("${fitory.seed.demo-member-email}") String demoEmail,
                       @Value("${fitory.seed.retry-interval}") Duration retryInterval,
                       @Value("${fitory.seed.wait-timeout}") Duration waitTimeout) {
        this.source = source;
        this.catalog = catalog;
        this.writer = writer;
        this.demoEmail = demoEmail;
        this.retryInterval = retryInterval;
        this.waitTimeout = waitTimeout;
    }

    /** 같은 주문을 두 번 넣지 않도록 주문 요청 번호를 고정한다. */
    static UUID requestId(int no) {
        return UUID.nameUUIDFromBytes(("fitory-seed-order-" + no).getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public void run(ApplicationArguments args) {
        Thread.ofVirtual().name("order-seed").start(this::seedWithRetry);
    }

    private void seedWithRetry() {
        long deadline = System.nanoTime() + waitTimeout.toNanos();
        while (true) {
            try {
                if (seedOnce()) {
                    return;
                }
            } catch (RuntimeException e) {
                log.info("시연 주문을 아직 넣을 수 없습니다. 다시 시도합니다: {}", e.getMessage());
            }
            if (System.nanoTime() > deadline) {
                log.warn("{} 동안 시연 회원이나 상품을 찾지 못해 시연 주문을 넣지 않았습니다", waitTimeout);
                return;
            }
            try {
                Thread.sleep(retryInterval);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    /**
     * 이미 넣었거나 이번에 넣었으면 true. 회원이나 상품 시드가 아직이면 아무것도 넣지 않고 false.
     * 의도한 사이즈가 있는 상품을 찾지 못한 주문은 건너뛴다. 다른 사이즈로 대체하지 않는다.
     */
    public boolean seedOnce() {
        if (DEMO_ORDERS.stream().anyMatch(order -> writer.exists(requestId(order.no())))) {
            return true;
        }
        OptionalLong memberId = source.memberIdByEmail(demoEmail);
        if (memberId.isEmpty() || !source.productsReady()) {
            return false;
        }
        Map<Pick, Long> variantIds = new LinkedHashMap<>();
        List<DemoOrder> found = new ArrayList<>();
        for (DemoOrder order : DEMO_ORDERS) {
            if (findVariants(order, variantIds)) {
                found.add(order);
            }
        }
        Map<Long, VariantInfo> infos = catalog.findVariants(variantIds.values());
        if (!infos.keySet().containsAll(variantIds.values())) {
            return false;
        }
        List<SeedOrder> orders = new ArrayList<>();
        for (DemoOrder order : found) {
            Instant placedAt = FIRST_PURCHASE.plus(PURCHASE_INTERVAL.multipliedBy(order.no() - 1));
            List<OrderLine> lines = order.picks().stream()
                    .map(pick -> line(infos.get(variantIds.get(pick)), pick.quantity()))
                    .toList();
            orders.add(new SeedOrder(requestId(order.no()), placedAt, placedAt.plus(CONFIRM_DELAY), lines));
        }
        writer.write(memberId.getAsLong(), orders);
        log.info("시연 회원 {}의 확정 주문 {}건과 이벤트를 넣었습니다", demoEmail, orders.size());
        return true;
    }

    /** 주문의 모든 품목을 찾으면 variantIds에 넣고 true. 하나라도 못 찾으면 그 주문은 넣지 않는다. */
    private boolean findVariants(DemoOrder order, Map<Pick, Long> variantIds) {
        Map<Pick, Long> picked = new LinkedHashMap<>();
        for (Pick pick : order.picks()) {
            OptionalLong variant = source.findVariant(pick.category(), pick.subType(), pick.fit(), pick.silhouette(),
                    pick.labels());
            if (variant.isEmpty()) {
                log.warn("시연 주문 {}번을 건너뜁니다. {} {} 상품 중 사이즈 {}이(가) 있는 것이 없습니다",
                        order.no(), pick.subType(), pick.fit(), pick.labels());
                return false;
            }
            picked.put(pick, variant.getAsLong());
        }
        variantIds.putAll(picked);
        return true;
    }

    private static OrderLine line(VariantInfo v, int quantity) {
        return new OrderLine(v.productId(), v.variantId(), v.brandName(), v.productName(), v.sizeLabel(),
                v.mainImage(), v.salePrice(), quantity);
    }
}
