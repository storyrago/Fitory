package com.fitory.size.infra.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.size.application.event.ReviewFitMarkedEvent;
import com.fitory.size.application.event.UnknownReviewEvent;
import com.fitory.size.domain.FitFeedback;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;

class ReviewEventParserTest {

    private final ReviewEventParser parser = new ReviewEventParser();

    @Test
    void 핏_표시_이벤트를_읽는다() {
        UUID id = UUID.randomUUID();

        var event = parser.parse("""
                {"eventId":"%s","type":"REVIEW_FIT_MARKED","orderLineId":10,"memberId":3,\
                "fit":"TIGHT","markedAt":"2026-12-11T10:00:00.123456Z"}""".formatted(id));

        assertThat(event).isEqualTo(new ReviewFitMarkedEvent(id, 10, 3, FitFeedback.TIGHT,
                Instant.parse("2026-12-11T10:00:00.123456Z")));
    }

    @Test
    void 모르는_종류는_넘기고_깨진_JSON은_예외다() {
        assertThat(parser.parse("{\"type\":\"REVIEW_DELETED\"}")).isEqualTo(new UnknownReviewEvent("REVIEW_DELETED"));
        assertThatThrownBy(() -> parser.parse("{not json")).isInstanceOf(JacksonException.class);
    }
}
