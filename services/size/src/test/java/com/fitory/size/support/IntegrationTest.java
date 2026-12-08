package com.fitory.size.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
public abstract class IntegrationTest {

    @Autowired
    protected JdbcClient jdbc;

    /** size_charts와 fit_eases는 Flyway가 넣은 기준 데이터라 비우지 않는다. */
    @BeforeEach
    void setUpBase() {
        jdbc.sql("""
                TRUNCATE reference_garment_measurements, reference_garments, member_size_profiles,
                         fit_preferences, processed_events RESTART IDENTITY""").update();
    }
}
