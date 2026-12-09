package com.fitory.member.support;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
public abstract class IntegrationTest {

    @Autowired
    protected JdbcClient jdbc;

    @Value("${local.server.port}")
    private int port;

    protected TestClient client;

    @BeforeEach
    void setUpBase() {
        jdbc.sql("TRUNCATE addresses, members RESTART IDENTITY").update();
        client = newClient();
    }

    protected TestClient newClient() {
        return new TestClient(port);
    }

    protected long signUp(String email, String password) {
        return client.post("/api/members", Map.of(
                "email", email, "password", password, "name", "홍길동",
                "phone", "01012345678", "termsAgreed", true)).body().get("id").asLong();
    }

    protected void login(String email, String password) {
        client.post("/api/auth/login", Map.of("email", email, "password", password));
    }
}
