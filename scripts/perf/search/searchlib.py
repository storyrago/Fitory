"""검색 측정에 쓰는 순수 함수: 검색어 변환, 질의 본문, 통계."""

import re
import statistics

MAX_LENGTH = 50
MAX_WORDS = 5

# 자바의 \s 와 같은 범위(ASCII 공백)로 나눈다.
_WHITESPACE = re.compile(r"[ \t\n\x0b\f\r]+")

# 설계서 6.1의 두 문장.
PG_TOP20 = """\
SELECT p.id
FROM products p JOIN product_search ps ON ps.product_id = p.id
WHERE p.status = 'ON_SALE' AND ps.document @@ to_tsquery('simple', %(query)s)
ORDER BY ts_rank(ps.document, to_tsquery('simple', %(query)s)) DESC, p.created_at DESC, p.id DESC
LIMIT 20"""

PG_COUNT = """\
SELECT count(*)
FROM products p JOIN product_search ps ON ps.product_id = p.id
WHERE p.status = 'ON_SALE' AND ps.document @@ to_tsquery('simple', %(query)s)"""


def _split_non_alnum(word: str) -> list[str]:
    """글자·숫자가 아닌 것을 단어를 나누는 자리로 본다(자바의 [^\\p{L}\\p{N}]+)."""
    parts: list[str] = []
    current: list[str] = []
    for ch in word:
        if ch.isalnum():
            current.append(ch)
        elif current:
            parts.append("".join(current))
            current = []
    if current:
        parts.append("".join(current))
    return parts


def to_tsquery(raw: str) -> str:
    """SearchQuery.toTsQuery와 같은 식을 만든다.

    자바는 빈 검색어에 빈 값을 돌려주지만, 측정에는 검색어가 꼭 있어야 하므로
    여기서는 자바가 거절하는 경우와 함께 모두 ValueError다.
    """
    text = (raw or "").strip()
    if not text:
        raise ValueError("검색어가 비었습니다.")
    if len(text) > MAX_LENGTH:
        raise ValueError(f"검색어는 {MAX_LENGTH}자까지 입력할 수 있습니다.")
    words = _WHITESPACE.split(text)
    if len(words) > MAX_WORDS:
        raise ValueError(f"검색어는 단어 {MAX_WORDS}개까지 입력할 수 있습니다.")
    terms = [part + ":*" for word in words for part in _split_non_alnum(word.lower())]
    if not terms:
        raise ValueError("검색어에 글자나 숫자가 있어야 합니다.")
    return " & ".join(terms)


def os_body(raw: str) -> dict:
    """OpenSearch 검색 본문(설계서 6.2). 검색어는 바꾸지 않고 nori에 맡긴다."""
    return {
        "query": {
            "bool": {
                "must": [
                    {
                        "multi_match": {
                            "query": raw,
                            "type": "cross_fields",
                            "operator": "and",
                            "fields": ["name_brand^1.0", "words^0.4"],
                        }
                    }
                ],
                "filter": [{"term": {"status": "ON_SALE"}}],
            }
        },
        "sort": [{"_score": "desc"}, {"created_at": "desc"}, {"product_id": "desc"}],
        "size": 20,
        "track_total_hits": True,
        "_source": False,
    }


def overlap(a: list[int], b: list[int]) -> int:
    """두 목록에 함께 있는 번호 수."""
    return len(set(a) & set(b))


def summarize(ms: list[float]) -> dict[str, float]:
    return {
        "median": statistics.median(ms),
        "p95": statistics.quantiles(ms, n=100, method="inclusive")[94],
        "max": max(ms),
    }


def read_queries(path: str) -> list[tuple[str, str]]:
    """`유형<TAB>검색어` 줄을 읽는다. `#`으로 시작하는 줄과 빈 줄은 건너뛴다."""
    queries: list[tuple[str, str]] = []
    with open(path, encoding="utf-8") as f:
        for number, line in enumerate(f, start=1):
            line = line.rstrip("\r\n")
            if not line.strip() or line.lstrip().startswith("#"):
                continue
            kind, sep, query = line.partition("\t")
            if not sep or not kind.strip() or not query.strip():
                raise ValueError(f"{path}:{number}: '유형<TAB>검색어' 형식이 아닙니다: {line!r}")
            queries.append((kind.strip(), query.strip()))
    return queries
