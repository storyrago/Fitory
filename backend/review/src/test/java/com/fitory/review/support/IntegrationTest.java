package com.fitory.review.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

// 이벤트 재시도 간격을 줄여 DLT 테스트와 product 장애 테스트가 오래 걸리지 않게 한다. 횟수(10번)는 실제 설정 그대로다
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "review.events.retry.initial-interval=50ms",
                "review.events.retry.max-interval=200ms",
                "review.events.unavailable-retry.initial-interval=50ms",
                "review.events.unavailable-retry.max-interval=200ms"})
@Import({TestcontainersConfiguration.class, FakeBeans.class})
public abstract class IntegrationTest {

    @Autowired
    protected JdbcClient jdbc;

    @Autowired
    protected FakeProductClient products;

    @Autowired
    protected FakeMemberClient members;

    @Autowired
    protected SwitchablePhotoStorage photoStorage;

    @Autowired
    protected TestS3 s3;

    @Value("${local.server.port}")
    private int port;

    @BeforeEach
    void setUpBase() {
        jdbc.sql("""
                TRUNCATE review_photos, reviews, review_eligibilities, review_outbox, processed_events,
                         product_review_stats RESTART IDENTITY""")
                .update();
        products.reset();
        members.reset();
        photoStorage.down(false);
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
