-- 측정용 상품명과 브랜드 이름에 쓸 단어 표. generate.sql보다 먼저 실행한다.
-- 다시 실행해도 되도록 표를 지우고 만든다.
-- rank 1이 가장 흔하다. generate.sql이 가중치 1 ÷ rank로 고른다.
\set ON_ERROR_STOP on

DROP TABLE IF EXISTS perf_modifiers, perf_colors, perf_brand_heads, perf_brand_tails;

-- 옷 상품명에 쓰이는 수식어 150개. 원본 600개의 말투(한글 표기, 한 단어)를 따랐다.
-- search_words에 이미 있는 단어(소재, 핏, 계절, 두께, 세부 유형)는 넣지 않는다. 맨 아래에서 검사한다.
CREATE TABLE perf_modifiers (rank int PRIMARY KEY, word text NOT NULL UNIQUE);

INSERT INTO perf_modifiers (rank, word)
SELECT ordinality, word
FROM unnest(ARRAY[
    '베이직', '클래식', '데일리', '스트라이프', '체크', '워싱', '빈티지', '크롭', '루즈', '헤비',
    '라이트', '캐주얼', '미니멀', '스탠다드', '에센셜', '프리미엄', '시그니처', '로고', '그래픽', '프린팅',
    '자수', '레터링', '무지', '솔리드', '모던', '릴렉스', '소프트', '피그먼트', '가먼트', '스트릿',
    '스포티', '아웃도어', '워크', '밀리터리', '유틸리티', '카고', '테크', '컴포트', '기모', '본딩',
    '퀼팅', '플리스', '코듀로이', '트위드', '헤링본', '깅엄', '타탄', '아가일', '도트', '플로럴',
    '페이즐리', '카모', '타이다이', '그라데이션', '배색', '컬러블록', '테이핑', '파이핑', '스티치', '컷팅',
    '데미지', '블리치', '인디고', '생지', '셀비지', '와플', '케이블', '꽈배기', '골지', '부클',
    '앙고라', '모헤어', '알파카', '메리노', '시어서커', '옥스포드', '포플린', '샴브레이', '트윌', '캔버스',
    '립스탑', '스웨이드', '레더', '에코', '리사이클', '오가닉', '수피마', '슬럽', '하프', '롱',
    '숏', '하이넥', '터틀넥', '모크넥', '브이넥', '라운드', '크루넥', '헨리넥', '오픈카라', '밴드카라',
    '버튼다운', '집업', '하프집업', '포켓', '더블', '싱글', '투웨이', '리버시블', '레이어드', '플리츠',
    '핀턱', '원턱', '투턱', '밴딩', '스트링', '벨티드', '테이퍼드', '부츠컷', '벌룬', '커브드',
    '플레어', '배기', '카펜터', '파라슈트', '트랙', '바시티', '코치', '사파리', '필드', '헌팅',
    '트렌치', '더플', '발마칸', '무스탕', '시어링', '경량', '구스', '방풍', '발수', '스트레치',
    '링클프리', '쿨링', '메쉬', '시스루', '자카드', '노르딕', '페어아일', '리미티드', '헤리티지', '아이비'
]) WITH ORDINALITY AS t (word, ordinality);

CREATE TABLE perf_colors (rank int PRIMARY KEY, word text NOT NULL UNIQUE);

INSERT INTO perf_colors (rank, word)
SELECT ordinality, word
FROM unnest(ARRAY[
    '블랙', '화이트', '네이비', '그레이', '차콜', '베이지', '아이보리', '브라운', '카키', '올리브',
    '블루', '스카이블루', '그린', '레드', '버건디', '핑크', '옐로우', '오렌지', '퍼플', '민트'
]) WITH ORDINALITY AS t (word, ordinality);

-- 브랜드 이름 = 앞말 + ' ' + 뒷말 (원본 "노던 웍스"와 같은 모양). 25 × 20 = 500가지.
-- 원본 브랜드 30개(앞말 10 × 뒷말 3)의 말을 그대로 넣었다. 그 30가지를 빼면 새로 만들 470개가 남는다.
CREATE TABLE perf_brand_heads (word text PRIMARY KEY);

INSERT INTO perf_brand_heads (word) VALUES
    ('노던'), ('어반'), ('모노'), ('블루'), ('그레이'), ('올리브'), ('코튼'), ('웨이브'), ('포레스트'), ('선데이'),
    ('리버'), ('하버'), ('메이플'), ('시더'), ('노마드'), ('아틀라스'), ('오로라'), ('루나'), ('솔라'), ('테라'),
    ('비스타'), ('코스트'), ('브릭'), ('앵커'), ('클라우드');

CREATE TABLE perf_brand_tails (word text PRIMARY KEY);

INSERT INTO perf_brand_tails (word) VALUES
    ('웍스'), ('스튜디오'), ('랩'),
    ('컴퍼니'), ('팩토리'), ('하우스'), ('클럽'), ('서플라이'), ('가먼츠'), ('어패럴'), ('웨어'), ('메이드'),
    ('룸'), ('아뜰리에'), ('스토어'), ('브로스'), ('유니온'), ('프로젝트'), ('아카이브'), ('워크숍');

-- 줄 수와 겹침 검사. 어긋나면 여기서 멈춘다.
DO $$
DECLARE
    overlap text;
BEGIN
    IF (SELECT count(*) FROM perf_modifiers) <> 150 THEN RAISE EXCEPTION 'perf_modifiers는 150줄이어야 한다'; END IF;
    IF (SELECT count(*) FROM perf_colors) <> 20 THEN RAISE EXCEPTION 'perf_colors는 20줄이어야 한다'; END IF;
    IF (SELECT count(*) FROM perf_brand_heads) <> 25 THEN RAISE EXCEPTION 'perf_brand_heads는 25줄이어야 한다'; END IF;
    IF (SELECT count(*) FROM perf_brand_tails) <> 20 THEN RAISE EXCEPTION 'perf_brand_tails는 20줄이어야 한다'; END IF;

    SELECT string_agg(m.word, ', ') INTO overlap
    FROM perf_modifiers m
    WHERE m.word IN (SELECT word FROM search_words
                     UNION ALL SELECT name FROM sub_types
                     UNION ALL SELECT word FROM perf_colors);
    IF overlap IS NOT NULL THEN
        RAISE EXCEPTION '수식어가 속성 검색어, 세부 유형 이름, 색과 겹친다: %', overlap;
    END IF;

    SELECT string_agg(c.word, ', ') INTO overlap
    FROM perf_colors c
    WHERE c.word IN (SELECT word FROM search_words UNION ALL SELECT name FROM sub_types);
    IF overlap IS NOT NULL THEN
        RAISE EXCEPTION '색이 속성 검색어, 세부 유형 이름과 겹친다: %', overlap;
    END IF;
END
$$;
