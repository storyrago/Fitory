package com.fitory.size.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

// 이벤트 재시도 간격을 줄여 DLT 테스트와 product 장애 테스트가 오래 걸리지 않게 한다. 횟수(주문 3번, 기준 옷 대기 10번)는 실제 설정 그대로다
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "fitory.kafka.retry.initial-interval=100ms",
                "size.events.unavailable-retry.initial-interval=50ms",
                "size.events.unavailable-retry.max-interval=200ms",
                "size.events.fit-target-retry.initial-interval=50ms",
                "size.events.fit-target-retry.max-interval=200ms"})
@Import({TestcontainersConfiguration.class, FakeBeans.class})
public abstract class IntegrationTest {

    @Autowired
    protected JdbcClient jdbc;

    @Autowired
    protected FakeProductSizeClient products;

    @Value("${local.server.port}")
    private int port;

    /** size_charts와 fit_eases는 Flyway가 넣은 기준 데이터라 비우지 않는다. */
    @BeforeEach
    void setUpBase() {
        jdbc.sql("""
                TRUNCATE reference_garment_measurements, reference_garments, member_size_profiles,
                         fit_preferences, processed_events RESTART IDENTITY""").update();
        products.reset();
    }

    protected TestClient newClient() {
        return new TestClient(port);
    }

    /** 이 회원으로 로그인한 상태의 클라이언트. */
    protected TestClient clientFor(long memberId) {
        TestClient c = newClient();
        c.cookie(TestKeys.cookieFor(memberId));
        return c;
    }
}
