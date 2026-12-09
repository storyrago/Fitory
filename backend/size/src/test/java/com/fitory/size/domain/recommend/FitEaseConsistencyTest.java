package com.fitory.size.domain.recommend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.MeasurementItem;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * 설정 정합. 평소 사이즈 변환의 여유분(V2 fit_eases, 둘레)과 핏 맞추기의 핏 단계(size.recommendation.fit-steps, 단면)는
 * "이웃 핏의 여유분 차이 ÷ 2 = 핏 단계"여야 같은 사람을 핏만 바꿔 봤을 때 결과가 같다.
 * 맞지 않는 칸은 EXCEPTIONS에 이유와 함께 이름을 올린다. 여유분은 V2 SQL 파일을 직접 읽는다(손으로 베끼지 않는다).
 */
class FitEaseConsistencyTest {

    private static final Pattern ROW = Pattern.compile(
            "\\('(TOP|OUTER|BOTTOM)',\\s*'(SLIM|REGULAR|SEMI_OVER|OVER)',\\s*'([A-Z_]+)',\\s*([0-9.]+),");

    /**
     * 알고 있는 어긋남. 바지 엉덩이 슬림 2.5와 레귤러 4.0은 서로 다른 두 문헌의 둘레 값이라 차이가 단면 0.75다.
     * 핏 단계(엉덩이 슬림→레귤러)는 가설 1.5다. 평소 사이즈 바지 문자 + 슬림이면 엉덩이가 0.75cm 크게 잡힌다(README 한계).
     */
    private static final Map<String, Double> EXCEPTIONS = Map.of("BOTTOM HIP SLIM→REGULAR", 0.75);

    @Test
    void 이웃_핏의_여유분_차이_절반이_핏_단계와_같거나_알고_있는_예외다() throws IOException {
        Map<String, Map<Fit, Double>> eases = readEases();
        RecommendationPolicy policy = RecommendationPolicy.defaults();
        int checked = 0;
        for (Map.Entry<String, Map<Fit, Double>> e : eases.entrySet()) {
            String[] key = e.getKey().split(" ");
            MeasurementItem item = MeasurementItem.valueOf(key[1]);
            List<Double> steps = policy.fitSteps().forItem(item);
            if (steps.isEmpty()) {
                // 핏 맞추기를 하지 않는 부위(허리)는 여유분이 핏마다 같아야 변환과 맞추기가 어긋나지 않는다
                assertThat(e.getValue().values()).as(e.getKey()).allMatch(v -> v.equals(e.getValue().get(Fit.SLIM)));
                checked++;
                continue;
            }
            Fit[] fits = Fit.values();
            for (int i = 0; i + 1 < fits.length; i++) {
                double half = (e.getValue().get(fits[i + 1]) - e.getValue().get(fits[i])) / 2;
                String name = "%s %s %s→%s".formatted(key[0], key[1], fits[i], fits[i + 1]);
                Double known = EXCEPTIONS.get(name);
                if (known != null) {
                    assertThat(half).as(name + "는 두 문헌값의 차이").isCloseTo(known, within(1e-9));
                    assertThat(half).as(name + "는 핏 단계와 다르다(예외가 풀렸으면 목록에서 뺀다)")
                            .isNotCloseTo(steps.get(i), within(1e-9));
                } else {
                    assertThat(half).as(name).isCloseTo(steps.get(i), within(1e-9));
                }
                checked++;
            }
        }
        assertThat(eases).containsKeys("TOP CHEST", "BOTTOM WAIST", "BOTTOM HIP");
        assertThat(checked).isEqualTo(3 + 3 + 1);
    }

    private static Map<String, Map<Fit, Double>> readEases() throws IOException {
        String sql;
        try (InputStream in = FitEaseConsistencyTest.class.getResourceAsStream(
                "/db/migration/V2__insert_size_reference_data.sql")) {
            assertThat(in).isNotNull();
            sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        String block = sql.substring(sql.indexOf("INSERT INTO fit_eases"));
        Map<String, Map<Fit, Double>> out = new HashMap<>();
        Matcher m = ROW.matcher(block);
        while (m.find()) {
            Category.valueOf(m.group(1));
            out.computeIfAbsent(m.group(1) + " " + m.group(3), k -> new EnumMap<>(Fit.class))
                    .put(Fit.valueOf(m.group(2)), Double.parseDouble(m.group(4)));
        }
        out.values().forEach(byFit -> assertThat(byFit).hasSize(Fit.values().length));
        return out;
    }
}
