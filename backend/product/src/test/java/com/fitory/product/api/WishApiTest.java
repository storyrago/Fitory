package com.fitory.product.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.support.IntegrationTest;
import com.fitory.product.support.TestClient;
import com.fitory.product.support.TestClient.Res;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class WishApiTest extends IntegrationTest {

    private long onSale;
    private long stopped;

    @BeforeEach
    void setUp() {
        long brand = brand("브랜드");
        onSale = product(brand, "TOP", "SHIRT", "셔츠", 39000, 0, "ON_SALE", "2026-01-01T00:00:00Z");
        stopped = product(brand, "TOP", "SHIRT", "옛 셔츠", 39000, 0, "STOPPED", "2026-01-02T00:00:00Z");
    }

    private List<String> outboxTypes() {
        return jdbc.sql("SELECT type FROM product_outbox ORDER BY created_at").query(String.class).list();
    }

    private static void assertWish(Res r, boolean wished, int count) {
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("wished").asBoolean()).isEqualTo(wished);
        assertThat(r.body().get("wishCount").asInt()).isEqualTo(count);
    }

    @Test
    void 찜하면_찜_수가_오르고_두_번_찜해도_한_번만_센다() {
        TestClient me = clientFor(3);

        assertWish(me.put("/api/products/" + onSale + "/wish"), true, 1);
        assertWish(me.put("/api/products/" + onSale + "/wish"), true, 1);
        assertWish(clientFor(4).put("/api/products/" + onSale + "/wish"), true, 2);

        assertThat(outboxTypes()).containsExactly("WISH_ADDED", "WISH_ADDED");
    }

    @Test
    void 찜을_풀면_찜_수가_내려가고_찜하지_않은_상품을_풀어도_성공이다() {
        TestClient me = clientFor(3);
        me.put("/api/products/" + onSale + "/wish");

        assertWish(me.delete("/api/products/" + onSale + "/wish"), false, 0);
        assertWish(me.delete("/api/products/" + onSale + "/wish"), false, 0);

        assertThat(outboxTypes()).containsExactly("WISH_ADDED", "WISH_REMOVED");
    }

    @Test
    void 이벤트_값에_번호_종류_시각_회원_상품이_있고_키는_상품_번호다() {
        clientFor(3).put("/api/products/" + onSale + "/wish");

        String id = jdbc.sql("SELECT id::text FROM product_outbox").query(String.class).single();
        long key = jdbc.sql("SELECT aggregate_id FROM product_outbox").query(Long.class).single();
        JsonNode payload = new JsonMapper().readTree(
                jdbc.sql("SELECT payload::text FROM product_outbox").query(String.class).single());
        assertThat(key).isEqualTo(onSale);
        assertThat(payload.get("eventId").asString()).isEqualTo(id);
        assertThat(payload.get("type").asString()).isEqualTo("WISH_ADDED");
        assertThat(payload.get("occurredAt").asString()).isNotBlank();
        assertThat(payload.get("memberId").asLong()).isEqualTo(3);
        assertThat(payload.get("productId").asLong()).isEqualTo(onSale);
    }

    @Test
    void 판매_정지_상품은_새로_찜할_수_없지만_풀_수는_있다() {
        Res r = clientFor(3).put("/api/products/" + stopped + "/wish");
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.body().get("code").asString()).isEqualTo("PRODUCT_NOT_ON_SALE");
        assertThat(r.body().get("message").asString()).isEqualTo("판매하지 않는 상품은 찜할 수 없습니다.");

        // 판매 중에 찜해 둔 뒤 판매가 멈춘 경우
        jdbc.sql("INSERT INTO wishes (member_id, product_id, created_at) VALUES (3, ?, now())").param(stopped).update();
        jdbc.sql("UPDATE products SET wish_count = 1 WHERE id = ?").param(stopped).update();
        assertWish(clientFor(3).delete("/api/products/" + stopped + "/wish"), false, 0);
    }

    @Test
    void 없는_상품은_404다() {
        Res put = clientFor(3).put("/api/products/999/wish");
        assertThat(put.status()).isEqualTo(404);
        assertThat(put.body().get("code").asString()).isEqualTo("PRODUCT_NOT_FOUND");
        assertThat(put.body().get("message").asString()).isEqualTo("상품을 찾을 수 없습니다.");
        assertThat(clientFor(3).delete("/api/products/999/wish").status()).isEqualTo(404);
    }

    @Test
    void 같은_회원이_동시에_두_번_찜해도_한_번만_센다() {
        CompletableFuture<Res> a = CompletableFuture.supplyAsync(() -> clientFor(3).put("/api/products/" + onSale + "/wish"));
        CompletableFuture<Res> b = CompletableFuture.supplyAsync(() -> clientFor(3).put("/api/products/" + onSale + "/wish"));
        CompletableFuture.allOf(a, b).join();

        assertThat(jdbc.sql("SELECT wish_count FROM products WHERE id = ?").param(onSale).query(Integer.class).single())
                .isEqualTo(1);
        assertThat(outboxTypes()).containsExactly("WISH_ADDED");
    }
}
