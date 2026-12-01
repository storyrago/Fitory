package com.fitory.order.support;

import com.fitory.order.application.VariantInfo;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

// Temporal 서버 없이 테스트용 서버를 프로세스 안에 띄운다
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.temporal.test-server.enabled=true")
@Import({TestcontainersConfiguration.class, FakeBeans.class})
public abstract class IntegrationTest {

    @Autowired
    protected JdbcClient jdbc;

    @Value("${local.server.port}")
    private int port;

    @Autowired
    protected FakeProductCatalog catalog;

    protected TestClient client;

    @BeforeEach
    void setUpBase() {
        jdbc.sql("TRUNCATE order_lines, orders, cart_items RESTART IDENTITY").update();
        catalog.reset();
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

    /** 이 회원으로 로그인한 상태의 클라이언트. */
    protected TestClient clientFor(long memberId) {
        TestClient c = newClient();
        c.cookie(TestKeys.cookieFor(memberId));
        return c;
    }
}
