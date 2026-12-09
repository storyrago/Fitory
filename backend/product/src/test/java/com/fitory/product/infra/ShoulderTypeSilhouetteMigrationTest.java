package com.fitory.product.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.support.IntegrationTest;
import java.util.List;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** V5가 이미 있는 상품에 카테고리별 기본값을 넣는지 본다. 별도 스키마에 V4까지 만든 뒤 V5를 적용한다. */
class ShoulderTypeSilhouetteMigrationTest extends IntegrationTest {

    private static final String SCHEMA = "v5_backfill";

    @Autowired
    DataSource dataSource;

    @AfterEach
    void dropSchema() {
        jdbc.sql("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE").update();
    }

    private Flyway flyway(String target) {
        return Flyway.configure()
                .dataSource(dataSource)
                .schemas(SCHEMA)
                .locations("classpath:db/migration")
                .target(target)
                .load();
    }

    private void insertProduct(String category, String subType) {
        jdbc.sql("""
                INSERT INTO %s.products (brand_id, category, sub_type, fit, name, description,
                                         list_price, discount_rate, status, created_at)
                VALUES (1, ?, ?, 'OVER', '상품', '설명', 10000, 0, 'ON_SALE', now())""".formatted(SCHEMA))
                .params(category, subType).update();
    }

    @Test
    void 기존_상품은_상의와_아우터에_NORMAL_바지에_STRAIGHT가_들어간다() {
        flyway("4").migrate();
        jdbc.sql("INSERT INTO %s.brands (name, description, logo_image) VALUES ('브랜드', '설명', '/b.svg')"
                .formatted(SCHEMA)).update();
        insertProduct("TOP", "HOODIE");
        insertProduct("OUTER", "COAT");
        insertProduct("BOTTOM", "DENIM");

        flyway("latest").migrate();

        List<String> rows = jdbc.sql("""
                SELECT category || ':' || coalesce(shoulder_type, '-') || ':' || coalesce(silhouette, '-')
                FROM %s.products ORDER BY id""".formatted(SCHEMA))
                .query(String.class).list();
        assertThat(rows).containsExactly("TOP:NORMAL:-", "OUTER:NORMAL:-", "BOTTOM:-:STRAIGHT");
    }
}
