package com.fitory.member.support;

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
}
