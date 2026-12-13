package com.fitory.product.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.domain.BusinessTime;
import com.fitory.product.support.IntegrationTest;
import com.fitory.product.support.TestClient.Res;
import java.time.LocalDate;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class InternalProductApiTest extends IntegrationTest {

    private final LocalDate today = LocalDate.now(BusinessTime.ZONE);
    private long b;

    @BeforeEach
    void setUp() {
        b = brand("노던 웍스");
    }

    @Test
    void 판매_중인_상품의_세부_유형과_출시일과_최근_30일_판매량을_번호순으로_준다() {
        // UTC 11월 30일 16시는 서울 시간으로 12월 1일 1시다
        long hoodie = product(b, "TOP", "HOODIE", "후드", 50000, 0, "ON_SALE", "2026-11-30T16:00:00Z");
        long m = variant(hoodie, "M", 1, 5, Map.of());
        long l = variant(hoodie, "L", 2, 5, Map.of());
        sales(m, today.toString(), 2);
        sales(l, today.minusDays(29).toString(), 3);
        // 30일 전은 기간 밖이다
        sales(l, today.minusDays(30).toString(), 100);
        long coat = product(b, "OUTER", "COAT", "코트", 200000, 0, "ON_SALE", "2026-01-01T00:00:00Z");
        product(b, "TOP", "SHIRT", "내린 셔츠", 30000, 0, "STOPPED", "2026-01-01T00:00:00Z");

        Res r = client.get("/internal/products/stats");

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body()).hasSize(2);
        JsonNode first = r.body().get(0);
        assertThat(first.get("productId").asLong()).isEqualTo(hoodie);
        assertThat(first.get("category").asString()).isEqualTo("TOP");
        assertThat(first.get("subType").asString()).isEqualTo("HOODIE");
        assertThat(first.get("launchedAt").asString()).isEqualTo("2026-12-01");
        assertThat(first.get("sales30d").asInt()).isEqualTo(5);
        JsonNode second = r.body().get(1);
        assertThat(second.get("productId").asLong()).isEqualTo(coat);
        assertThat(second.get("sales30d").asInt()).isZero();
    }

    @Test
    void 카드는_판매_중인_상품만_목록_항목과_같은_모양으로_준다() {
        long p = product(b, "TOP", "SHIRT", "옥스포드 셔츠", 39900, 15, "ON_SALE", "2026-01-01T00:00:00Z");
        image(p, "MAIN", "/images/products/1/main.svg", 1);
        variant(p, "M", 1, 0, Map.of());
        long stopped = product(b, "TOP", "SHIRT", "내린 셔츠", 30000, 0, "STOPPED", "2026-01-01T00:00:00Z");

        Res r = client.get("/internal/products/cards?ids=" + p + "," + stopped + ",999");

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body()).hasSize(1);
        JsonNode card = r.body().get(0);
        assertThat(card.get("id").asLong()).isEqualTo(p);
        assertThat(card.get("brandName").asString()).isEqualTo("노던 웍스");
        assertThat(card.get("name").asString()).isEqualTo("옥스포드 셔츠");
        assertThat(card.get("mainImage").asString()).isEqualTo("/images/products/1/main.svg");
        assertThat(card.get("listPrice").asInt()).isEqualTo(39900);
        assertThat(card.get("discountRate").asInt()).isEqualTo(15);
        assertThat(card.get("salePrice").asInt()).isEqualTo(33915);
        assertThat(card.get("soldOut").asBoolean()).isTrue();
    }

    @Test
    void 카드_번호가_없거나_100개를_넘거나_숫자가_아니면_400이다() {
        assertThat(client.get("/internal/products/cards").status()).isEqualTo(400);
        String many = IntStream.rangeClosed(1, 101).mapToObj(Integer::toString).collect(Collectors.joining(","));
        assertThat(client.get("/internal/products/cards?ids=" + many).status()).isEqualTo(400);
        Res bad = client.get("/internal/products/cards?ids=1,abc");
        assertThat(bad.status()).isEqualTo(400);
        assertThat(bad.body().get("code").asString()).isEqualTo("INVALID_INPUT");
    }
}
