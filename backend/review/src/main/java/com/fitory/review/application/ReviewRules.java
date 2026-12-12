package com.fitory.review.application;

import org.springframework.stereotype.Component;

/** 후기 글 규칙. 앞뒤 공백을 뺀 글자(코드 포인트) 수가 review.content.min-length ~ max-length여야 한다. */
@Component
public class ReviewRules {

    private final ReviewProperties.Content content;

    public ReviewRules(ReviewProperties props) {
        this.content = props.content();
    }

    /** 앞뒤 공백을 뺀 글을 돌려준다. 범위 밖이면 400. */
    public String checkContent(String raw) {
        String stripped = raw == null ? "" : raw.strip();
        int length = stripped.codePointCount(0, stripped.length());
        if (length < content.minLength() || length > content.maxLength()) {
            throw ApiException.field(ErrorCode.INVALID_INPUT, "content",
                    "후기는 %d자 이상 %d자 이하로 써 주세요.".formatted(content.minLength(), content.maxLength()));
        }
        return stripped;
    }
}
