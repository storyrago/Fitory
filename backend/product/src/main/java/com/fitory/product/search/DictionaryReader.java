package com.fitory.product.search;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** nori 사용자 사전에 넣을 단어를 뽑는다. 속성 검색어, 세부 유형 이름, 브랜드 이름처럼 DB가 이미 아는 말만 쓴다. */
@Component
class DictionaryReader {

    private final JdbcClient jdbc;

    DictionaryReader(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** 띄어 쓴 이름은 단어로 나누고, 소문자로 바꾸어 중복 없이 준다. */
    List<String> words() {
        return jdbc.sql("""
                        SELECT DISTINCT lower(word) AS word
                        FROM (
                            SELECT regexp_split_to_table(word, '\\s+') AS word FROM search_words
                            UNION ALL
                            SELECT regexp_split_to_table(name, '\\s+') FROM sub_types
                            UNION ALL
                            SELECT regexp_split_to_table(name, '\\s+') FROM brands
                        ) w
                        WHERE word <> ''
                        ORDER BY 1""")
                .query(String.class)
                .list();
    }
}
