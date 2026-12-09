package com.fitory.payment.support;

import java.time.OffsetDateTime;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

// payment에는 HTTP API가 없다. Temporal 서버 없이 테스트용 서버를 프로세스 안에 띄운다
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.temporal.test-server.enabled=true")
@Import({TestcontainersConfiguration.class, ControllableGateway.Config.class})
public abstract class IntegrationTest {

    @Autowired
    protected JdbcClient jdbc;

    @Autowired
    protected ControllableGateway gateway;

    @BeforeEach
    void setUpBase() {
        jdbc.sql("TRUNCATE refunds, payments").update();
        gateway.reset();
    }

    protected int rows(long orderId) {
        return jdbc.sql("SELECT count(*) FROM payments WHERE order_id = ?").param(orderId).query(Integer.class).single();
    }

    protected String status(long orderId) {
        return jdbc.sql("SELECT status FROM payments WHERE order_id = ?").param(orderId).query(String.class).single();
    }

    /** null일 수 있는 열(amount, failure_reason)은 행 전체로 읽는다. */
    protected Map<String, Object> row(long orderId) {
        return jdbc.sql("SELECT amount, failure_reason FROM payments WHERE order_id = ?")
                .param(orderId).query().singleRow();
    }

    protected OffsetDateTime updatedAt(long orderId) {
        return jdbc.sql("SELECT updated_at FROM payments WHERE order_id = ?")
                .param(orderId).query(OffsetDateTime.class).single();
    }
}
