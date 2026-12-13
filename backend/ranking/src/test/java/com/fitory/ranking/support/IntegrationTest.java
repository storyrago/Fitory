package com.fitory.ranking.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

// 정기 동기화를 끈다. 테스트는 StatsSyncService.syncOnce()를 직접 부른다
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "ranking.sync.enabled=false")
@Import({TestcontainersConfiguration.class, FakeBeans.class})
public abstract class IntegrationTest {

    @Autowired
    protected JdbcClient jdbc;

    @Autowired
    protected FakeProductClient products;

    @Autowired
    protected FakeReviewClient reviews;

    @Value("${local.server.port}")
    private int port;

    @BeforeEach
    void setUpBase() {
        jdbc.sql("TRUNCATE product_stats, rating_baseline, member_views, member_purchases, processed_events").update();
        products.reset();
        reviews.reset();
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
