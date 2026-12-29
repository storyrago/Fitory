-- 단어별 문서 수. 검색어를 고르는 근거로 쓴다(queries.txt).
SELECT word, ndoc FROM ts_stat('SELECT document FROM product_search') ORDER BY ndoc DESC, word;
