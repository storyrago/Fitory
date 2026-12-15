package com.fitory.product.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** 화면의 검색어를 to_tsquery('simple', …)에 넣을 식으로 바꾼다(설계서 5.2). */
public final class SearchQuery {

    public static final int MAX_LENGTH = 50;
    public static final int MAX_WORDS = 5;

    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static final Pattern NOT_WORD = Pattern.compile("[^\\p{L}\\p{N}]+");

    private SearchQuery() {}

    /**
     * 단어마다 앞부분 일치(:*)로 묶고 모두 맞아야 하도록(&) 잇는다. 글자와 숫자만 남기므로 검색어에서 tsquery 연산자가 들어오지 않는다.
     * 기호는 단어를 나누는 자리로 본다(to_tsvector와 같다). 비었거나 공백뿐이면 빈 값이다.
     *
     * @throws IllegalArgumentException 50자나 단어 5개를 넘거나, 글자·숫자가 하나도 없을 때. 메시지는 화면 문구다
     */
    public static Optional<String> toTsQuery(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String text = raw.strip();
        if (text.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("검색어는 " + MAX_LENGTH + "자까지 입력할 수 있습니다.");
        }
        String[] words = WHITESPACE.split(text);
        if (words.length > MAX_WORDS) {
            throw new IllegalArgumentException("검색어는 단어 " + MAX_WORDS + "개까지 입력할 수 있습니다.");
        }
        List<String> terms = new ArrayList<>();
        for (String word : words) {
            for (String part : NOT_WORD.split(word.toLowerCase(Locale.ROOT))) {
                if (!part.isEmpty()) {
                    terms.add(part + ":*");
                }
            }
        }
        if (terms.isEmpty()) {
            throw new IllegalArgumentException("검색어에 글자나 숫자가 있어야 합니다.");
        }
        return Optional.of(String.join(" & ", terms));
    }
}
