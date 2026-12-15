package com.fitory.ranking.application;

import com.fitory.ranking.domain.picks.PickRules;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** application.yml의 ranking.* 값. 기본값과 근거는 설계서 10장. */
@ConfigurationProperties("ranking")
public record RankingProperties(Sync sync, int windowDays, Picks picks, Best best) {

    public RankingProperties {
        if (windowDays < 1) {
            throw new IllegalArgumentException("기간은 1일 이상이어야 합니다: " + windowDays);
        }
    }

    /** enabled가 false면 정기 동기화를 하지 않는다(테스트용). retryInterval은 받지 못했을 때 다시 해 보는 간격. */
    public record Sync(boolean enabled, Duration interval, Duration retryInterval) {

        public Sync {
            if (interval == null || retryInterval == null || retryInterval.compareTo(interval) > 0) {
                throw new IllegalArgumentException("동기화 재시도 간격은 동기화 간격보다 길 수 없습니다");
            }
        }
    }

    public record Picks(int totalSlots, int maxSections, int minSlotsPerSection, int purchaseWeight,
                        double commonSalesShare, int newProductDays, int maxNewSlots, int wishWeight) {

        public Picks {
            if (maxSections < 1 || minSlotsPerSection < 1 || (long) maxSections * minSlotsPerSection > totalSlots) {
                throw new IllegalArgumentException("구역 수 × 구역마다 최소 자리가 전체 자리보다 많을 수 없습니다");
            }
            if (commonSalesShare <= 0 || commonSalesShare > 1) {
                throw new IllegalArgumentException("흔한 상품 판매량 비율은 0보다 크고 1 이하여야 합니다: " + commonSalesShare);
            }
            if (purchaseWeight < 0 || wishWeight < 0 || newProductDays < 1 || maxNewSlots < 0) {
                throw new IllegalArgumentException("구매·찜 가중치, 신상품 기간, 신상품 자리 값을 확인하세요");
            }
        }

        public PickRules rules() {
            return new PickRules(totalSlots, maxSections, minSlotsPerSection, purchaseWeight, commonSalesShare,
                    newProductDays, maxNewSlots, wishWeight);
        }
    }

    public record Best(int pageSize, int maxPages) {

        public Best {
            if (pageSize < 1 || maxPages < 1) {
                throw new IllegalArgumentException("페이지 크기와 최대 페이지는 1 이상이어야 합니다");
            }
        }
    }
}
