package com.fitory.product.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class SearchQueryTest {

    @Test
    void 단어마다_앞부분_일치로_바꾸고_AND로_잇는다() {
        assertThat(SearchQuery.toTsQuery("  린넨   셔츠 ")).contains("린넨:* & 셔츠:*");
    }

    @Test
    void 소문자로_바꾸고_기호는_단어를_나누는_자리로_본다() {
        assertThat(SearchQuery.toTsQuery("T-Shirt")).contains("t:* & shirt:*");
        assertThat(SearchQuery.toTsQuery("셔츠!")).contains("셔츠:*");
    }

    @Test
    void tsquery_연산자는_들어가지_않는다() {
        assertThat(SearchQuery.toTsQuery("'a' | b & !c")).contains("a:* & b:* & c:*");
    }

    @Test
    void 비었거나_공백뿐이면_빈_값이다() {
        assertThat(SearchQuery.toTsQuery(null)).isEmpty();
        assertThat(SearchQuery.toTsQuery("")).isEmpty();
        assertThat(SearchQuery.toTsQuery("   ")).isEmpty();
    }

    @Test
    void 글자나_숫자가_하나도_없으면_거절한다() {
        assertThatThrownBy(() -> SearchQuery.toTsQuery("!!! ??"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("검색어에 글자나 숫자가 있어야 합니다.");
    }

    @Test
    void 오십_자와_단어_다섯_개까지_받는다() {
        assertThat(SearchQuery.toTsQuery("가".repeat(50))).isPresent();
        assertThat(SearchQuery.toTsQuery("a b c d e")).contains("a:* & b:* & c:* & d:* & e:*");

        assertThatThrownBy(() -> SearchQuery.toTsQuery("가".repeat(51)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("검색어는 50자까지 입력할 수 있습니다.");
        assertThatThrownBy(() -> SearchQuery.toTsQuery("a b c d e f"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("검색어는 단어 5개까지 입력할 수 있습니다.");
    }
}
