package com.fitory.size.api;

import static com.fitory.size.domain.MeasurementItem.CHEST;
import static com.fitory.size.domain.MeasurementItem.TOTAL_LENGTH;
import static com.fitory.size.support.SizeTestData.cancelAll;
import static com.fitory.size.support.SizeTestData.exclude;
import static com.fitory.size.support.SizeTestData.insertGarment;
import static com.fitory.size.support.SizeTestData.insertUsualSize;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.size.application.product.ProductSizeInfo;
import com.fitory.size.application.product.SizeOption;
import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.ShoulderType;
import com.fitory.size.domain.SubType;
import com.fitory.size.support.FakeProductSizeClient;
import com.fitory.size.support.IntegrationTest;
import com.fitory.size.support.TestClient;
import com.fitory.size.support.TestClient.Res;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;

class RecommendationApiTest extends IntegrationTest {

    /** README "사이즈 추천 > 계산 방식"의 계산 예시 상품. 반팔티 레귤러, 가슴 S 50 / M 52.5 / L 55 / XL 57.5, 총장 68 / 70 / 72 / 74. */
    private static final long TEE = 12;
    private static final long JACKET = 13;
    /** 2-B 설계서 4.5의 재킷 레귤러. 가슴 56 / 58.5 / 61 / 63.5, 총장 68 / 70 / 72 / 74. */
    private static final long JACKET4 = 14;

    @Autowired
    private FakeProductSizeClient products;

    private TestClient member1;

    @BeforeEach
    void setUp() {
        products.reset();
        products.put(tee());
        products.put(jacket());
        products.put(jacket4());
        member1 = clientFor(1);
    }

    private static SizeOption size(long variantId, String label, double chest, double length) {
        return new SizeOption(variantId, label, Map.of(
                CHEST, BigDecimal.valueOf(chest), TOTAL_LENGTH, BigDecimal.valueOf(length)));
    }

    private static ProductSizeInfo tee() {
        return new ProductSizeInfo(TEE, "브랜드", "기본 반팔티", Category.TOP, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR,
                ShoulderType.NORMAL, null, List.of(size(44, "S", 50, 68), size(45, "M", 52.5, 70),
                size(46, "L", 55, 72), size(47, "XL", 57.5, 74)));
    }

    private static ProductSizeInfo jacket() {
        return new ProductSizeInfo(JACKET, "브랜드", "자켓", Category.OUTER, SubType.JACKET, Fit.REGULAR,
                ShoulderType.NORMAL, null, List.of(size(50, "M", 56, 70), size(51, "L", 58.5, 72)));
    }

    private static ProductSizeInfo jacket4() {
        return new ProductSizeInfo(JACKET4, "브랜드", "재킷", Category.OUTER, SubType.JACKET, Fit.REGULAR,
                ShoulderType.NORMAL, null, List.of(size(60, "S", 56, 68), size(61, "M", 58.5, 70),
                size(62, "L", 61, 72), size(63, "XL", 63.5, 74)));
    }

    /** README 계산 예시의 세 벌. 최근 구매 순으로 ①, ②, ③이 되도록 구매 시각을 둔다. */
    private long[] givenExampleGarments() {
        long sweatshirt = insertGarment(jdbc, 1, "브랜드A", "맨투맨", "L", SubType.SWEATSHIRT, "REGULAR",
                Instant.parse("2026-12-03T00:00:00Z"), CHEST, 54.0, TOTAL_LENGTH, 71.0);
        long tee = insertGarment(jdbc, 1, "브랜드B", "반팔티", "L", SubType.SHORT_SLEEVE_TEE, "REGULAR",
                Instant.parse("2026-12-02T00:00:00Z"), CHEST, 55.5, TOTAL_LENGTH, 72.5);
        long overTee = insertGarment(jdbc, 1, "브랜드C", "오버 반팔티", "M", SubType.SHORT_SLEEVE_TEE, "OVER",
                Instant.parse("2026-12-01T00:00:00Z"), CHEST, 64.0, TOTAL_LENGTH, 73.0);
        return new long[] {sweatshirt, tee, overTee};
    }

    private Res recommend(TestClient c, long productId) {
        return c.get("/api/sizes/recommendations?productId=" + productId);
    }

    private static List<String> strings(JsonNode array) {
        List<String> out = new ArrayList<>();
        array.forEach(n -> out.add(n.asString()));
        return out;
    }

    private static List<Double> positions(JsonNode ladder) {
        List<Double> out = new ArrayList<>();
        ladder.get("points").forEach(p -> out.add(p.get("position").asDouble()));
        return out;
    }

    @Test
    void A1_비로그인이면_상품을_부르지_않고_LOGIN_REQUIRED를_준다() {
        Res r = recommend(newClient(), TEE);

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("status").asString()).isEqualTo("LOGIN_REQUIRED");
        assertThat(r.body().get("sizes")).isEmpty();
        assertThat(r.body().get("ladder").isNull()).isTrue();
        assertThat(products.requestedProductIds()).isEmpty();
    }

    @Test
    void A2_README_계산_예시를_API로_재현한다() {
        long[] ids = givenExampleGarments();

        Res r = recommend(member1, TEE);

        assertThat(r.status()).isEqualTo(200);
        JsonNode b = r.body();
        assertThat(b.get("status").asString()).isEqualTo("RECOMMENDED");
        assertThat(b.get("category").asString()).isEqualTo("TOP");
        assertThat(strings(b.get("sizes"))).containsExactly("L");
        assertThat(b.get("preference").isNull()).isTrue();
        assertThat(b.get("basis").get("garmentCount").asInt()).isEqualTo(3);
        assertThat(b.get("basis").get("usesUsualSize").asBoolean()).isFalse();
        assertThat(strings(b.get("ladder").get("sizeLabels"))).containsExactly("S", "M", "L", "XL");
        assertThat(b.get("ladder").get("position").asDouble()).isEqualTo(2.05);
        assertThat(positions(b.get("ladder"))).containsExactly(1.6, 2.23, 2.15);
        JsonNode first = b.get("ladder").get("points").get(0);
        assertThat(first.get("garmentId").asLong()).isEqualTo(ids[0]);
        assertThat(first.get("name").asString()).isEqualTo("브랜드A 맨투맨");
        assertThat(first.get("usualSize").asBoolean()).isFalse();
        assertThat(b.get("summary").get("smallerCount").asInt()).isEqualTo(1);
        assertThat(b.get("summary").get("largerCount").asInt()).isEqualTo(2);
        assertThat(b.get("summary").get("closestGarmentName").asString()).isEqualTo("브랜드C 오버 반팔티");
        assertThat(b.get("differences")).isEmpty();
        assertThat(b.get("missingItems")).isEmpty();
        assertThat(b.get("noDataReason").isNull()).isTrue();
    }

    @Test
    void A3_기준에서_뺀_옷은_다시_계산할_때_빠진다() {
        long[] ids = givenExampleGarments();
        exclude(jdbc, ids[1]);

        JsonNode b = recommend(member1, TEE).body();

        // (1.6 × 0.5 + 2.15 × 0.5) ÷ 1.0 = 1.875 → L(화면 1.88). 두 벌 모두 L을 가리킨다
        assertThat(b.get("status").asString()).isEqualTo("RECOMMENDED");
        assertThat(strings(b.get("sizes"))).containsExactly("L");
        assertThat(b.get("basis").get("garmentCount").asInt()).isEqualTo(2);
        assertThat(b.get("ladder").get("position").asDouble()).isEqualTo(1.88);
    }

    @Test
    void A4_남의_옷과_뺀_옷과_모두_취소된_옷만_있으면_NO_PROFILE이다() {
        insertGarment(jdbc, 2, "브랜드", "남의 반팔티", "L", SubType.SHORT_SLEEVE_TEE, "REGULAR",
                Instant.parse("2026-12-01T00:00:00Z"), CHEST, 55.0);
        long excluded = insertGarment(jdbc, 1, "브랜드", "뺀 반팔티", "L", SubType.SHORT_SLEEVE_TEE, "REGULAR",
                Instant.parse("2026-12-01T00:00:00Z"), CHEST, 55.0);
        long cancelled = insertGarment(jdbc, 1, "브랜드", "취소한 반팔티", "L", SubType.SHORT_SLEEVE_TEE, "REGULAR",
                Instant.parse("2026-12-01T00:00:00Z"), CHEST, 55.0);
        exclude(jdbc, excluded);
        cancelAll(jdbc, cancelled);

        JsonNode b = recommend(member1, TEE).body();

        assertThat(b.get("status").asString()).isEqualTo("NO_DATA");
        assertThat(b.get("noDataReason").asString()).isEqualTo("NO_PROFILE");
        assertThat(b.get("ladder").isNull()).isTrue();
        assertThat(b.get("summary").isNull()).isTrue();
    }

    @Test
    void A5_평소_사이즈만_있으면_가상의_옷_한_벌로_추천한다() {
        // 기준 데이터: 상의 L 가슴 93~101(가운데 97), 레귤러 여유분 11 → (97 + 11) ÷ 2 = 54 → 1 + 1.5 ÷ 2.5 = 1.6
        insertUsualSize(jdbc, 1, "L", "32");

        JsonNode b = recommend(member1, TEE).body();

        assertThat(b.get("status").asString()).isEqualTo("CLOSE");
        assertThat(strings(b.get("sizes"))).containsExactly("M", "L");
        assertThat(b.get("basis").get("garmentCount").asInt()).isZero();
        assertThat(b.get("basis").get("usesUsualSize").asBoolean()).isTrue();
        JsonNode point = b.get("ladder").get("points").get(0);
        assertThat(point.get("garmentId").isNull()).isTrue();
        assertThat(point.get("usualSize").asBoolean()).isTrue();
        assertThat(point.get("name").asString()).isEqualTo("평소 사이즈 L");
        assertThat(point.get("position").asDouble()).isEqualTo(1.6);
        // 평소 사이즈는 가슴만 만든다
        assertThat(strings(b.get("missingItems"))).containsExactly("TOTAL_LENGTH");
        assertThat(b.get("summary").get("closestGarmentName").isNull()).isTrue();
    }

    /**
     * 산 상의 세 벌(README 계산 예시)과 상의 평소 사이즈 L(가슴 (97 + 11) ÷ 2 = 54)로 재킷을 본다.
     * 보정 가슴: 맨투맨 54 + 6 = 60, 반팔티 55.5 + 6 = 61.5, 오버 반팔티 64 − 9.5 + 6 = 60.5, 평소 사이즈 54 + 6 = 60.
     * 위치 1.6 / 2.2 / 1.8 / 1.6, 가중치 0.3 / 0.3 / 0.15 / 0.15 → 전체 위치 1.65 ÷ 0.9 = 1.83, 모두 L을 가리킴.
     */
    @Test
    void A6_아우터를_산_적이_없어도_산_상의와_상의_평소_사이즈로_추천하고_주의_문구를_켠다() {
        insertUsualSize(jdbc, 1, "L", "32");
        long[] tops = givenExampleGarments();

        JsonNode b = recommend(member1, JACKET4).body();

        assertThat(b.get("status").asString()).isEqualTo("RECOMMENDED");
        assertThat(strings(b.get("sizes"))).containsExactly("L");
        assertThat(b.get("ladder").get("position").asDouble()).isEqualTo(1.83);
        assertThat(positions(b.get("ladder"))).containsExactly(1.6, 2.2, 1.8, 1.6);
        b.get("ladder").get("points").forEach(p -> assertThat(p.get("sourceCategory").asString()).isEqualTo("TOP"));
        assertThat(b.get("ladder").get("points").get(0).get("garmentId").asLong()).isEqualTo(tops[0]);
        assertThat(b.get("basis").get("garmentCount").asInt()).isEqualTo(3);
        assertThat(b.get("basis").get("usesUsualSize").asBoolean()).isTrue();
        assertThat(b.get("basis").get("crossCategoryShare").asDouble()).isEqualTo(1.0);
        assertThat(b.get("basis").get("crossCategoryWarning").asBoolean()).isTrue();
        assertThat(strings(b.get("missingItems"))).containsExactly("TOTAL_LENGTH");
    }

    /** A6에 재킷 M(가슴 59, 위치 1.2, 가중치 1.0)을 더한다. 전체 위치 2.85 ÷ 1.9 = 1.5 → 근소 M·L, 상의 비중 0.9 ÷ 1.9 = 0.47. */
    @Test
    void A6b_아우터를_사면_상의_비중이_줄고_주의_문구가_꺼진다() {
        insertUsualSize(jdbc, 1, "L", "32");
        givenExampleGarments();
        long jacket = insertGarment(jdbc, 1, "브랜드D", "재킷", "M", SubType.JACKET, "REGULAR",
                Instant.parse("2026-11-20T00:00:00Z"), CHEST, 59.0);

        JsonNode b = recommend(member1, JACKET4).body();

        assertThat(b.get("status").asString()).isEqualTo("CLOSE");
        assertThat(strings(b.get("sizes"))).containsExactly("M", "L");
        assertThat(b.get("ladder").get("position").asDouble()).isEqualTo(1.5);
        JsonNode first = b.get("ladder").get("points").get(0);
        assertThat(first.get("garmentId").asLong()).isEqualTo(jacket);
        assertThat(first.get("sourceCategory").asString()).isEqualTo("OUTER");
        assertThat(b.get("basis").get("garmentCount").asInt()).isEqualTo(4);
        assertThat(b.get("basis").get("crossCategoryShare").asDouble()).isEqualTo(0.47);
        assertThat(b.get("basis").get("crossCategoryWarning").asBoolean()).isFalse();
    }

    @Test
    void A6c_아우터도_후보가_하나도_없으면_NO_PROFILE이다() {
        JsonNode b = recommend(member1, JACKET4).body();

        assertThat(b.get("status").asString()).isEqualTo("NO_DATA");
        assertThat(b.get("noDataReason").asString()).isEqualTo("NO_PROFILE");
    }

    @Test
    void A7_근소할_때_저장한_선호를_함께_준다() {
        // 가슴 53.5 → 1.4, 총장 70.8 → 1.4. 근소 [M, L]
        insertGarment(jdbc, 1, "브랜드", "반팔티", "M", SubType.SHORT_SLEEVE_TEE, "REGULAR",
                Instant.parse("2026-12-01T00:00:00Z"), CHEST, 53.5, TOTAL_LENGTH, 70.8);

        JsonNode before = recommend(member1, TEE).body();
        jdbc.sql("INSERT INTO fit_preferences (member_id, category, preference) VALUES (1, 'TOP', 'ROOMY')").update();
        JsonNode after = recommend(member1, TEE).body();

        assertThat(before.get("status").asString()).isEqualTo("CLOSE");
        assertThat(strings(before.get("sizes"))).containsExactly("M", "L");
        assertThat(before.get("preference").isNull()).isTrue();
        assertThat(after.get("status").asString()).isEqualTo("CLOSE");
        assertThat(strings(after.get("sizes"))).containsExactly("M", "L");
        assertThat(after.get("preference").asString()).isEqualTo("ROOMY");
        // 넉넉하게 → 보여 주는 사이즈는 L. 1.4는 L보다 작은 쪽
        assertThat(after.get("summary").get("smallerCount").asInt()).isEqualTo(1);
    }

    @Test
    void A8_product가_응답하지_않으면_503이다() {
        givenExampleGarments();
        products.down(true);

        Res r = recommend(member1, TEE);

        assertThat(r.status()).isEqualTo(503);
        assertThat(r.body().get("code").asString()).isEqualTo("DEPENDENCY_UNAVAILABLE");
    }

    @Test
    void A9_없는_상품이면_404다() {
        Res r = recommend(member1, 999);

        assertThat(r.status()).isEqualTo(404);
        assertThat(r.body().get("code").asString()).isEqualTo("PRODUCT_NOT_FOUND");
    }

    @Test
    void A10_productId가_없거나_숫자가_아니면_400이다() {
        assertThat(member1.get("/api/sizes/recommendations").status()).isEqualTo(400);
        assertThat(member1.get("/api/sizes/recommendations?productId=abc").body().get("code").asString())
                .isEqualTo("INVALID_INPUT");
    }

    /**
     * README 계산 예시에서 오버 반팔티에 잘 맞음을 붙이면 가중치가 0.5 → 0.75가 된다.
     * 전체 위치 (1.6 × 0.5 + 2.225 × 1.0 + 2.15 × 0.75) ÷ 2.25 = 2.06. 지우면 2.05로 돌아온다.
     */
    @Test
    void A11_핏_표시를_붙이면_전체_위치가_바뀌고_지우면_돌아온다() {
        long[] ids = givenExampleGarments();
        Map<String, Object> good = new java.util.HashMap<>();
        good.put("fitFeedback", "GOOD");
        Map<String, Object> clear = new java.util.HashMap<>();
        clear.put("fitFeedback", null);

        member1.put("/api/sizes/garments/" + ids[2] + "/fit-feedback", good);
        double marked = recommend(member1, TEE).body().get("ladder").get("position").asDouble();
        member1.put("/api/sizes/garments/" + ids[2] + "/fit-feedback", clear);
        double cleared = recommend(member1, TEE).body().get("ladder").get("position").asDouble();

        assertThat(marked).isEqualTo(2.06);
        assertThat(cleared).isEqualTo(2.05);
    }
}
