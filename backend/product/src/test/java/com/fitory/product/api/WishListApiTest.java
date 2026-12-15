package com.fitory.product.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.support.IntegrationTest;
import com.fitory.product.support.TestClient.Res;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class WishListApiTest extends IntegrationTest {

    private long brand;
    private long a;
    private long b;
    private long c;
    private long d;

    private static List<Long> ids(Res r) {
        List<Long> ids = new ArrayList<>();
        r.body().get("items").forEach(item -> ids.add(item.get("id").asLong()));
        return ids;
    }

    private static JsonNode item(Res r, long id) {
        for (JsonNode item : r.body().get("items")) {
            if (item.get("id").asLong() == id) {
                return item;
            }
        }
        throw new AssertionError("목록에 없는 상품: " + id);
    }

    private void wish(long memberId, long productId) {
        assertThat(clientFor(memberId).put("/api/products/" + productId + "/wish").status()).isEqualTo(200);
    }

    @BeforeEach
    void setUp() {
        brand = brand("브랜드");
        a = product(brand, "TOP", "SHIRT", "A", 10000, 0, "ON_SALE", "2026-01-01T00:00:00Z");
        b = product(brand, "TOP", "SHIRT", "B", 10000, 0, "ON_SALE", "2026-01-02T00:00:00Z");
        c = product(brand, "TOP", "SHIRT", "C", 10000, 0, "ON_SALE", "2026-01-03T00:00:00Z");
        d = product(brand, "TOP", "SHIRT", "D", 10000, 0, "ON_SALE", "2026-01-04T00:00:00Z");
    }

    @Test
    void 목록과_상세에_찜_수와_내_찜_여부를_싣는다() {
        wish(3, a);
        wish(4, a);
        wish(4, b);

        Res mine = clientFor(3).get("/api/products?category=TOP");
        assertThat(item(mine, a).get("wishCount").asInt()).isEqualTo(2);
        assertThat(item(mine, a).get("wished").asBoolean()).isTrue();
        assertThat(item(mine, b).get("wishCount").asInt()).isEqualTo(1);
        assertThat(item(mine, b).get("wished").asBoolean()).isFalse();

        Res anonymous = client.get("/api/products?category=TOP");
        assertThat(item(anonymous, a).get("wished").asBoolean()).isFalse();

        Res detail = clientFor(3).get("/api/products/" + a);
        assertThat(detail.body().get("wishCount").asInt()).isEqualTo(2);
        assertThat(detail.body().get("wished").asBoolean()).isTrue();
        assertThat(client.get("/api/products/" + a).body().get("wished").asBoolean()).isFalse();
    }

    @Test
    void 찜_많은순은_찜_수_내림차순이고_같으면_최신순이다() {
        wish(3, a);
        wish(4, a);
        wish(3, b);

        assertThat(ids(client.get("/api/products?category=TOP&sort=wish_desc"))).containsExactly(a, b, d, c);
    }

    @Test
    void 내_찜_목록은_최근_찜한_순이고_판매가_멈춘_상품도_남는다() {
        wish(3, a);
        wish(3, c);
        wish(3, b);
        jdbc.sql("UPDATE products SET status = 'STOPPED' WHERE id = ?").param(c).update();

        Res r = clientFor(3).get("/api/me/wishes");

        assertThat(r.status()).isEqualTo(200);
        assertThat(ids(r)).containsExactly(b, c, a);
        assertThat(r.body().get("totalCount").asLong()).isEqualTo(3);
        assertThat(item(r, c).get("status").asString()).isEqualTo("STOPPED");
        assertThat(item(r, b).get("wished").asBoolean()).isTrue();
        assertThat(clientFor(4).get("/api/me/wishes").body().get("items").size()).isZero();
    }

    @Test
    void 내_찜_목록은_한_페이지에_20개다() {
        for (int i = 0; i < 21; i++) {
            long p = product(brand, "TOP", "SHIRT", "P" + i, 10000, 0, "ON_SALE", "2026-02-01T00:00:00Z");
            jdbc.sql("INSERT INTO wishes (member_id, product_id, created_at) VALUES (3, ?, now() + make_interval(secs => ?))")
                    .params(p, i).update();
        }

        Res first = clientFor(3).get("/api/me/wishes");
        Res second = clientFor(3).get("/api/me/wishes?page=2");

        assertThat(first.body().get("items").size()).isEqualTo(20);
        assertThat(first.body().get("totalPages").asInt()).isEqualTo(2);
        assertThat(second.body().get("items").size()).isEqualTo(1);
        assertThat(clientFor(3).get("/api/me/wishes?page=0").status()).isEqualTo(400);
    }
}
