package com.fitory.product.seed;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 3-B 시드 설정. 통계값(monthFactors ~ markdownDepthWeights)은 seed-hm-stats.yml에서,
 * 나머지 가설값은 application.yml에서 읽는다.
 *
 * @param baseDate            시드가 "오늘"로 삼는 날. 가격 이력의 열린 줄과 판매량이 이 날에서 끝난다
 * @param supplyDaysMedian    재고를 다 파는 데 걸리는 날의 중앙값. 하루 판매 속도 = 재고 ÷ 이 값(가설)
 * @param supplyDaysSigma     위 값의 로그 표준편차(가설)
 * @param salesHistoryDays    판매량을 만드는 기간(기준일 포함)
 * @param markdownAgeMinDays  지금 할인이 시작된 날의 범위: 기준일에서 min~max일 전(가설)
 * @param newArrivalCount     출시일을 최근 30일 안으로 옮길 신상품 수
 */
@ConfigurationProperties("fitory.insight-seed")
public record InsightSeedProperties(LocalDate baseDate, String source, List<Double> monthFactors,
                                    List<Double> launchWeekFactors, List<Integer> firstMarkdownDays,
                                    Map<Integer, Integer> markdownDepthWeights, double supplyDaysMedian,
                                    double supplyDaysSigma, int salesHistoryDays, int markdownAgeMinDays,
                                    int markdownAgeMaxDays, int newArrivalCount) {
}
