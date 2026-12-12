package com.fitory.review.application.photo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.review.application.ApiException;
import com.fitory.review.application.ErrorCode;
import com.fitory.review.application.ReviewProperties;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

class PhotoRulesTest {

    private static final long FIVE_MB = 5L * 1024 * 1024;

    private final PhotoRules rules = new PhotoRules(new ReviewProperties(10, new ReviewProperties.Content(10, 1000),
            new ReviewProperties.Photo(3, DataSize.ofMegabytes(5), List.of("image/jpeg", "image/png", "image/webp"),
                    Duration.ofMinutes(10), Duration.ofDays(1), Duration.ofHours(1), 100),
            new ReviewProperties.R2("", "auto", "", "", "", "")));

    private static ErrorCode codeOf(Runnable r) {
        try {
            r.run();
        } catch (ApiException e) {
            return e.code();
        }
        return null;
    }

    @Test
    void 허용한_형식과_크기만_받는다() {
        rules.checkUpload("image/jpeg", 1);
        rules.checkUpload("image/png", FIVE_MB);
        rules.checkUpload("image/webp", 1000);

        assertThat(codeOf(() -> rules.checkUpload("image/gif", 1000))).isEqualTo(ErrorCode.INVALID_INPUT);
        assertThat(codeOf(() -> rules.checkUpload(null, 1000))).isEqualTo(ErrorCode.INVALID_INPUT);
        assertThat(codeOf(() -> rules.checkUpload("image/jpeg", 0))).isEqualTo(ErrorCode.INVALID_INPUT);
        assertThat(codeOf(() -> rules.checkUpload("image/jpeg", FIVE_MB + 1))).isEqualTo(ErrorCode.INVALID_INPUT);
    }

    @Test
    void 파일_키는_회원_번호와_UUID와_확장자로_만든다() {
        assertThat(rules.newObjectKey(3, "image/jpeg")).matches("reviews/3/[0-9a-f-]{36}\\.jpg");
        assertThat(rules.newObjectKey(3, "image/png")).endsWith(".png");
        assertThat(rules.newObjectKey(3, "image/webp")).endsWith(".webp");
        assertThat(rules.newObjectKey(3, "image/jpeg")).isNotEqualTo(rules.newObjectKey(3, "image/jpeg"));
    }

    @Test
    void 파일_키_목록은_세_개까지_중복_없이() {
        assertThat(rules.checkKeys(null)).isEmpty();
        assertThat(rules.checkKeys(List.of("a", "b", "c"))).containsExactly("a", "b", "c");

        assertThatThrownBy(() -> rules.checkKeys(List.of("a", "b", "c", "d"))).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> rules.checkKeys(List.of("a", "a"))).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> rules.checkKeys(Arrays.asList("a", null))).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> rules.checkKeys(List.of(" "))).isInstanceOf(ApiException.class);
    }

    @Test
    void 올라간_파일의_크기와_형식을_다시_본다() {
        assertThat(rules.acceptable(new StoredObject(1000, "image/png"))).isTrue();
        assertThat(rules.acceptable(new StoredObject(FIVE_MB + 1, "image/png"))).isFalse();
        assertThat(rules.acceptable(new StoredObject(1000, "text/html"))).isFalse();
        assertThat(rules.acceptable(new StoredObject(1000, null))).isFalse();
    }
}
