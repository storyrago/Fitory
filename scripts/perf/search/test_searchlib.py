import pytest
from searchlib import PG_COUNT, PG_TOP20, os_body, overlap, read_queries, summarize, to_tsquery


def test_to_tsquery_matches_java_rules():
    assert to_tsquery("린넨 셔츠") == "린넨:* & 셔츠:*"
    assert to_tsquery("  T-Shirt ") == "t:* & shirt:*"
    assert to_tsquery("울") == "울:*"


def test_to_tsquery_rejects_symbols_only():
    with pytest.raises(ValueError):
        to_tsquery("!!!")


def test_pg_statements_follow_spec():
    for sql in (PG_TOP20, PG_COUNT):
        assert "p.status = 'ON_SALE'" in sql
        assert "ps.document @@ to_tsquery('simple', %(query)s)" in sql
    assert "ORDER BY ts_rank(ps.document, to_tsquery('simple', %(query)s)) DESC, p.created_at DESC, p.id DESC" in PG_TOP20
    assert "LIMIT 20" in PG_TOP20
    assert "count(*)" in PG_COUNT


def test_os_body_counts_all_hits():
    assert os_body("셔츠")["track_total_hits"] is True


def test_os_body_uses_cross_fields():
    match = os_body("린넨 셔츠")["query"]["bool"]["must"][0]["multi_match"]
    assert match == {
        "query": "린넨 셔츠",
        "type": "cross_fields",
        "operator": "and",
        "fields": ["name_brand^1.0", "words^0.4"],
    }


def test_os_body_filters_and_sorts_like_pg():
    body = os_body("셔츠")
    assert body["query"]["bool"]["filter"] == [{"term": {"status": "ON_SALE"}}]
    assert body["sort"] == [{"_score": "desc"}, {"created_at": "desc"}, {"product_id": "desc"}]
    assert body["size"] == 20
    assert body["_source"] is False


def test_overlap_counts_shared_ids():
    assert overlap([1, 2, 3], [3, 4, 1]) == 2
    assert overlap([], [1]) == 0


def test_summarize():
    stats = summarize([float(n) for n in range(1, 101)])
    assert stats["median"] == 50.5
    assert stats["max"] == 100.0
    assert 95.0 <= stats["p95"] <= 96.0


def test_read_queries_skips_comments_and_blanks(tmp_path):
    f = tmp_path / "q.txt"
    f.write_text("# 주석\n\n흔한 한 단어\t셔츠\n결과 없음\t없는단어\n", encoding="utf-8")
    assert read_queries(str(f)) == [("흔한 한 단어", "셔츠"), ("결과 없음", "없는단어")]
