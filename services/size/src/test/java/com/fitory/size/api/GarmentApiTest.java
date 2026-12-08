package com.fitory.size.api;

import static com.fitory.size.domain.MeasurementItem.CHEST;
import static com.fitory.size.domain.MeasurementItem.WAIST;
import static com.fitory.size.support.SizeTestData.cancelAll;
import static com.fitory.size.support.SizeTestData.insertGarment;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.size.domain.SubType;
import com.fitory.size.support.IntegrationTest;
import com.fitory.size.support.TestClient;
import com.fitory.size.support.TestClient.Res;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class GarmentApiTest extends IntegrationTest {

    private TestClient member1;

    @BeforeEach
    void setUp() {
        member1 = clientFor(1);
    }

    private boolean included(long garmentId) {
        return jdbc.sql("SELECT included FROM reference_garments WHERE id = ?")
                .param(garmentId).query(Boolean.class).single();
    }

    @Test
    void G1_같은_카테고리의_내_기준_옷을_최근_구매_순으로_준다() {
        long older = insertGarment(jdbc, 1, "브랜드A", "반팔티", "L", SubType.SHORT_SLEEVE_TEE, "REGULAR",
                Instant.parse("2026-11-01T00:00:00Z"), CHEST, 55.0);
        long newer = insertGarment(jdbc, 1, "브랜드B", "셔츠", "100", SubType.SHIRT, "SEMI_OVER",
                Instant.parse("2026-12-01T10:00:00Z"), CHEST, 60.0);
        insertGarment(jdbc, 1, "브랜드C", "데님", "32", SubType.DENIM, "REGULAR",
                Instant.parse("2026-12-02T00:00:00Z"), WAIST, 42.0);
        insertGarment(jdbc, 2, "브랜드D", "남의 반팔티", "M", SubType.SHORT_SLEEVE_TEE, "REGULAR",
                Instant.parse("2026-12-03T00:00:00Z"), CHEST, 52.0);
        long cancelled = insertGarment(jdbc, 1, "브랜드E", "취소한 반팔티", "L", SubType.SHORT_SLEEVE_TEE, "REGULAR",
                Instant.parse("2026-12-04T00:00:00Z"), CHEST, 55.0);
        cancelAll(jdbc, cancelled);

        Res r = member1.get("/api/sizes/garments?category=TOP");

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body()).hasSize(2);
        JsonNode first = r.body().get(0);
        assertThat(first.get("id").asLong()).isEqualTo(newer);
        assertThat(first.get("brandName").asString()).isEqualTo("브랜드B");
        assertThat(first.get("productName").asString()).isEqualTo("셔츠");
        assertThat(first.get("sizeLabel").asString()).isEqualTo("100");
        assertThat(first.get("subType").asString()).isEqualTo("SHIRT");
        assertThat(first.get("fit").asString()).isEqualTo("SEMI_OVER");
        assertThat(first.get("purchasedAt").asString()).isEqualTo("2026-12-01T10:00:00Z");
        assertThat(first.get("remainingQuantity").asInt()).isEqualTo(1);
        assertThat(first.get("included").asBoolean()).isTrue();
        assertThat(r.body().get(1).get("id").asLong()).isEqualTo(older);
    }

    @Test
    void G2_내_옷을_기준에서_빼고_다시_넣는다() {
        long id = insertGarment(jdbc, 1, "브랜드A", "반팔티", "L", SubType.SHORT_SLEEVE_TEE, "REGULAR",
                Instant.parse("2026-11-01T00:00:00Z"), CHEST, 55.0);

        Res off = member1.patch("/api/sizes/garments/" + id, Map.of("included", false));
        boolean afterOff = included(id);
        Res on = member1.patch("/api/sizes/garments/" + id, Map.of("included", true));

        assertThat(off.status()).isEqualTo(200);
        assertThat(off.body().get("id").asLong()).isEqualTo(id);
        assertThat(off.body().get("included").asBoolean()).isFalse();
        assertThat(afterOff).isFalse();
        assertThat(on.body().get("included").asBoolean()).isTrue();
        assertThat(included(id)).isTrue();
    }

    @Test
    void G2b_기준에서_뺀_옷도_목록에는_included_false로_남는다() {
        long id = insertGarment(jdbc, 1, "브랜드A", "반팔티", "L", SubType.SHORT_SLEEVE_TEE, "REGULAR",
                Instant.parse("2026-11-01T00:00:00Z"), CHEST, 55.0);
        member1.patch("/api/sizes/garments/" + id, Map.of("included", false));

        Res r = member1.get("/api/sizes/garments?category=TOP");

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body()).hasSize(1);
        assertThat(r.body().get(0).get("id").asLong()).isEqualTo(id);
        assertThat(r.body().get(0).get("included").asBoolean()).isFalse();
    }

    @Test
    void G3_다른_회원의_옷을_바꾸면_404이고_그대로다() {
        long others = insertGarment(jdbc, 2, "브랜드A", "반팔티", "L", SubType.SHORT_SLEEVE_TEE, "REGULAR",
                Instant.parse("2026-11-01T00:00:00Z"), CHEST, 55.0);

        Res r = member1.patch("/api/sizes/garments/" + others, Map.of("included", false));

        assertThat(r.status()).isEqualTo(404);
        assertThat(r.body().get("code").asString()).isEqualTo("GARMENT_NOT_FOUND");
        assertThat(included(others)).isTrue();
    }

    @Test
    void G4_없는_옷이면_404다() {
        Res r = member1.patch("/api/sizes/garments/999", Map.of("included", false));

        assertThat(r.status()).isEqualTo(404);
        assertThat(r.body().get("code").asString()).isEqualTo("GARMENT_NOT_FOUND");
    }

    @Test
    void G5_included가_없거나_카테고리가_틀리면_400이다() {
        long id = insertGarment(jdbc, 1, "브랜드A", "반팔티", "L", SubType.SHORT_SLEEVE_TEE, "REGULAR",
                Instant.parse("2026-11-01T00:00:00Z"), CHEST, 55.0);
        Map<String, Object> nullIncluded = new HashMap<>();
        nullIncluded.put("included", null);

        assertThat(member1.patch("/api/sizes/garments/" + id, nullIncluded).body().get("code").asString())
                .isEqualTo("INVALID_INPUT");
        assertThat(member1.get("/api/sizes/garments?category=SHOES").status()).isEqualTo(400);
        assertThat(member1.get("/api/sizes/garments").status()).isEqualTo(400);
    }

    @Test
    void G6_로그인하지_않으면_401이다() {
        TestClient anonymous = newClient();

        assertThat(anonymous.get("/api/sizes/garments?category=TOP").status()).isEqualTo(401);
        Res r = anonymous.patch("/api/sizes/garments/1", Map.of("included", false));
        assertThat(r.status()).isEqualTo(401);
        assertThat(r.body().get("code").asString()).isEqualTo("LOGIN_REQUIRED");
    }
}
