package com.fitory.ranking.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.ranking.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

class RankingSchemaTest extends IntegrationTest {

    @Test
    void 같은_날_같은_상품_조회는_한_줄만_남는다() {
        String sql = """
                INSERT INTO member_views (member_id, product_id, view_date) VALUES (1, 2, DATE '2026-12-14')
                ON CONFLICT DO NOTHING""";
        jdbc.sql(sql).update();
        jdbc.sql(sql).update();

        assertThat(jdbc.sql("SELECT count(*) FROM member_views").query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void 기준값은_번호_1인_한_줄뿐이다() {
        jdbc.sql("INSERT INTO rating_baseline VALUES (1, 4.20, 3, now())").update();

        assertThatThrownBy(() -> jdbc.sql("INSERT INTO rating_baseline VALUES (2, 4.20, 3, now())").update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 취소_수량은_구매_수량을_넘을_수_없다() {
        assertThatThrownBy(() -> jdbc.sql("""
                INSERT INTO member_purchases (order_line_id, member_id, product_id, quantity, cancelled_quantity, confirmed_at)
                VALUES (1, 3, 75, 1, 2, now())""").update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
