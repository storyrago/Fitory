-- nori 사용자 사전에 넣을 단어. DB가 이미 알고 있는 말만 쓴다:
-- 속성 검색어(search_words), 세부 유형 이름, 브랜드 이름. 띄어 쓴 이름은 단어로 나눈다.
-- 상품명의 수식어와 색은 DB에 따로 없으므로 넣지 않는다.
SELECT DISTINCT lower(word) AS word
FROM (
    SELECT regexp_split_to_table(word, '\s+') AS word FROM search_words
    UNION ALL
    SELECT regexp_split_to_table(name, '\s+') FROM sub_types
    UNION ALL
    SELECT regexp_split_to_table(name, '\s+') FROM brands
) w
WHERE word <> ''
ORDER BY 1;
