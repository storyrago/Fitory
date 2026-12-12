package com.fitory.product.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.support.IntegrationTest;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class InsightSeedPropertiesTest extends IntegrationTest {

    @Autowired
    InsightSeedProperties props;

    @Test
    void 통계값_파일과_설정을_함께_읽는다() {
        assertThat(props.baseDate()).isEqualTo(LocalDate.parse("2026-12-12"));
        assertThat(props.source()).isIn("HYPOTHESIS", "HM_KAGGLE_2022");
        assertThat(props.monthFactors()).hasSize(12).allMatch(f -> f > 0);
        assertThat(props.launchWeekFactors()).hasSize(8).allMatch(f -> f > 0);
        assertThat(props.firstMarkdownDays()).hasSize(5).isSorted();
        assertThat(props.markdownDepthWeights()).isNotEmpty();
        assertThat(props.markdownDepthWeights().keySet()).allMatch(depth -> depth >= 10 && depth <= 60);
        assertThat(props.supplyDaysMedian()).isEqualTo(40);
        assertThat(props.salesHistoryDays()).isEqualTo(90);
        assertThat(props.markdownAgeMinDays()).isEqualTo(7);
        assertThat(props.markdownAgeMaxDays()).isEqualTo(100);
        assertThat(props.newArrivalCount()).isEqualTo(6);
    }
}
