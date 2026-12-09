package com.fitory.size.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.size.support.IntegrationTest;
import com.fitory.size.support.TestClient;
import com.fitory.size.support.TestClient.Res;
import com.fitory.size.support.TestKeys;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class SizeProfileApiTest extends IntegrationTest {

    private static final String PROFILE = "/api/sizes/profile";
    private static final String OPTIONS = "/api/sizes/profile/options";
    private static final List<String> FIELDS = List.of("topSystem", "topLabel", "bottomSystem", "bottomLabel", "usualFit");

    /** null도 그대로 JSON에 넣는다. */
    private static Map<String, Object> body(String topSystem, String topLabel, String bottomSystem, String bottomLabel,
                                            String usualFit) {
        Map<String, Object> body = new HashMap<>();
        body.put("topSystem", topSystem);
        body.put("topLabel", topLabel);
        body.put("bottomSystem", bottomSystem);
        body.put("bottomLabel", bottomLabel);
        body.put("usualFit", usualFit);
        return body;
    }

    private static void assertError(Res r, int status, String code) {
        assertThat(r.status()).isEqualTo(status);
        assertThat(r.body().get("code").asString()).isEqualTo(code);
    }

    private static void assertFieldError(Res r, String field) {
        assertError(r, 400, "INVALID_INPUT");
        assertThat(r.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo(field);
    }

    private static void assertProfile(JsonNode body, String topSystem, String topLabel, String bottomSystem,
                                      String bottomLabel, String usualFit) {
        List<String> expected = new ArrayList<>();
        expected.add(topSystem);
        expected.add(topLabel);
        expected.add(bottomSystem);
        expected.add(bottomLabel);
        expected.add(usualFit);
        for (int i = 0; i < FIELDS.size(); i++) {
            JsonNode value = body.get(FIELDS.get(i));
            assertThat(value).as(FIELDS.get(i) + " 항목이 응답에 있어야 한다").isNotNull();
            if (expected.get(i) == null) {
                assertThat(value.isNull()).as(FIELDS.get(i)).isTrue();
            } else {
                assertThat(value.asString()).as(FIELDS.get(i)).isEqualTo(expected.get(i));
            }
        }
    }

    private static List<String> strings(JsonNode array) {
        List<String> values = new ArrayList<>();
        for (int i = 0; i < array.size(); i++) {
            values.add(array.get(i).asString());
        }
        return values;
    }

    @Test
    void 로그인하지_않았거나_토큰이_만료되면_401이다() {
        assertError(newClient().get(PROFILE), 401, "LOGIN_REQUIRED");
        assertError(newClient().put(PROFILE, body("KR_TOP_LETTER", "L", null, null, null)), 401, "LOGIN_REQUIRED");

        TestClient expired = newClient();
        expired.cookie(TestKeys.expiredCookieFor(3));
        assertError(expired.get(PROFILE), 401, "LOGIN_REQUIRED");
    }

    @Test
    void 저장한_적이_없으면_모두_null이다() {
        Res r = clientFor(3).get(PROFILE);

        assertThat(r.status()).isEqualTo(200);
        assertProfile(r.body(), null, null, null, null, null);
    }

    @Test
    void 저장하면_같은_값을_돌려주고_다시_조회된다() {
        TestClient member = clientFor(3);

        Res put = member.put(PROFILE, body("KR_TOP_LETTER", "L", "KR_BOTTOM_INCH", "32", "SEMI_OVER"));

        assertThat(put.status()).isEqualTo(200);
        assertProfile(put.body(), "KR_TOP_LETTER", "L", "KR_BOTTOM_INCH", "32", "SEMI_OVER");
        assertProfile(member.get(PROFILE).body(), "KR_TOP_LETTER", "L", "KR_BOTTOM_INCH", "32", "SEMI_OVER");
        assertThat(jdbc.sql("SELECT count(*) FROM member_size_profiles WHERE member_id = 3 AND updated_at IS NOT NULL")
                .query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void 다시_저장하면_통째로_바뀐다() {
        TestClient member = clientFor(3);
        member.put(PROFILE, body("KR_TOP_LETTER", "L", "KR_BOTTOM_INCH", "32", "SEMI_OVER"));

        Res put = member.put(PROFILE, body("KR_TOP_NUMBER", "95", null, null, null));

        assertThat(put.status()).isEqualTo(200);
        assertProfile(member.get(PROFILE).body(), "KR_TOP_NUMBER", "95", null, null, null);
    }

    @Test
    void 다른_회원의_평소_사이즈는_보이지_않는다() {
        clientFor(3).put(PROFILE, body("KR_TOP_LETTER", "L", null, null, null));

        assertProfile(clientFor(4).get(PROFILE).body(), null, null, null, null, null);
    }

    @Test
    void 표에_없는_라벨이면_400이고_저장된_값은_그대로다() {
        TestClient member = clientFor(3);
        member.put(PROFILE, body("KR_TOP_LETTER", "L", "KR_BOTTOM_INCH", "32", "SEMI_OVER"));

        assertFieldError(member.put(PROFILE, body("KR_TOP_LETTER", "XXXL", null, null, null)), "topLabel");
        assertFieldError(member.put(PROFILE, body(null, null, "KR_BOTTOM_INCH", "40", null)), "bottomLabel");

        assertProfile(member.get(PROFILE).body(), "KR_TOP_LETTER", "L", "KR_BOTTOM_INCH", "32", "SEMI_OVER");
    }

    @Test
    void 상의와_바지_표기를_바꿔_넣으면_400이다() {
        TestClient member = clientFor(3);

        assertFieldError(member.put(PROFILE, body("KR_BOTTOM_INCH", "32", null, null, null)), "topSystem");
        assertFieldError(member.put(PROFILE, body(null, null, "KR_TOP_LETTER", "L", null)), "bottomSystem");
    }

    @Test
    void 표기와_라벨_중_하나만_있으면_400이다() {
        TestClient member = clientFor(3);

        assertFieldError(member.put(PROFILE, body("KR_TOP_LETTER", null, null, null, null)), "topLabel");
        assertFieldError(member.put(PROFILE, body(null, "L", null, null, null)), "topSystem");
        assertFieldError(member.put(PROFILE, body(null, null, "KR_BOTTOM_LETTER", null, null)), "bottomLabel");
    }

    @Test
    void 모르는_값이면_400이다() {
        TestClient member = clientFor(3);

        assertError(member.put(PROFILE, body("KR_TOP_LETTER", "L", null, null, "LOOSE")), 400, "INVALID_INPUT");
        assertError(member.put(PROFILE, body("US_LETTER", "L", null, null, null)), 400, "INVALID_INPUT");
    }

    @Test
    void 모두_비워_저장할_수_있다() {
        Res put = clientFor(3).put(PROFILE, body(null, null, null, null, null));

        assertThat(put.status()).isEqualTo(200);
        assertProfile(put.body(), null, null, null, null, null);
        assertThat(jdbc.sql("SELECT count(*) FROM member_size_profiles WHERE member_id = 3").query(Long.class).single())
                .isEqualTo(1);
    }

    @Test
    void 고를_수_있는_라벨은_로그인하지_않아도_본다() {
        Res r = newClient().get(OPTIONS);

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.text().indexOf("KR_TOP_LETTER")).isLessThan(r.text().indexOf("KR_TOP_NUMBER"));
        assertThat(r.text().indexOf("KR_TOP_NUMBER")).isLessThan(r.text().indexOf("KR_BOTTOM_LETTER"));
        assertThat(r.text().indexOf("KR_BOTTOM_LETTER")).isLessThan(r.text().indexOf("KR_BOTTOM_INCH"));
        assertThat(strings(r.body().get("KR_TOP_LETTER"))).containsExactly("M", "L", "XL");
        assertThat(strings(r.body().get("KR_TOP_NUMBER"))).containsExactly("85", "90", "95", "100", "105", "110");
        assertThat(strings(r.body().get("KR_BOTTOM_LETTER"))).containsExactly("M", "L", "XL");
        assertThat(strings(r.body().get("KR_BOTTOM_INCH")))
                .containsExactly("28", "29", "30", "31", "32", "33", "34", "35", "36");
    }
}
