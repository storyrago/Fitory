package com.fitory.order.support;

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

    protected TestClient client;

    @BeforeEach
    void setUpBase() {
        jdbc.sql("TRUNCATE order_lines, orders, cart_items RESTART IDENTITY").update();
        client = newClient();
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
