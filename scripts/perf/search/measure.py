# /// script
# requires-python = ">=3.12"
# dependencies = ["psycopg[binary]>=3.2"]
# ///
"""같은 검색어를 PostgreSQL 전문 검색과 OpenSearch(nori)에 보내 시간과 결과를 잰다.

    uv run scripts/perf/search/measure.py --scale 100k

검색어마다 pg_top20 → pg_count → os 순서로 워밍업을 버리고 잰다. 요청은 하나씩
차례로 보내고, 연결은 처음에 맺은 것을 끝까지 쓴다.
"""

import argparse
import csv
import http.client
import json
import sys
import time
from pathlib import Path

import psycopg

from searchlib import PG_COUNT, PG_TOP20, os_body, overlap, read_queries, summarize, to_tsquery

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]

EXPECTED_PRODUCTS = {"100k": 100_000, "1m": 1_000_000}
NAMES_SQL = "SELECT id, name FROM products WHERE id = ANY(%(ids)s)"

TIMINGS_HEADER = ["scale", "type", "query", "engine", "run", "ms", "took_ms"]
RESULTS_HEADER = [
    "scale", "type", "query", "pg_total", "os_total", "os_total_relation",
    "overlap20", "pg_only", "os_only",
]


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="PostgreSQL 전문 검색과 OpenSearch(nori)의 검색 시간과 결과를 잰다."
    )
    parser.add_argument("--scale", required=True, choices=sorted(EXPECTED_PRODUCTS),
                        help="지금 들어 있는 상품 규모. 출력 파일 이름에 붙는다")
    parser.add_argument("--queries", default=str(HERE / "queries.txt"),
                        help="검색어 파일(유형<TAB>검색어). 기본: scripts/perf/search/queries.txt")
    parser.add_argument("--out", default=str(REPO / "docs/performance/search-pg-vs-opensearch-raw"),
                        help="출력 폴더. 기본: docs/performance/search-pg-vs-opensearch-raw")
    parser.add_argument("--os-index", default="products", help="OpenSearch 인덱스 이름 (기본 products)")
    parser.add_argument("--tag", default="",
                        help="출력 파일 이름 뒤에 붙는 말. 예: dict → timings-100k-dict.csv")
    parser.add_argument("--warmup", type=int, default=10, help="버리는 횟수 (기본 10)")
    parser.add_argument("--runs", type=int, default=100, help="재는 횟수 (기본 100)")
    parser.add_argument("--pg", default="postgresql://postgres:perf_pw@localhost:5434/product_db",
                        help="측정용 PostgreSQL 주소")
    parser.add_argument("--os", default="localhost:9201", help="측정용 OpenSearch 주소(host:port)")
    args = parser.parse_args()
    if args.warmup < 0:
        parser.error("--warmup은 0 이상이어야 합니다")
    if args.runs < 2:
        parser.error("--runs는 2 이상이어야 합니다(p95를 내려면 값이 둘은 있어야 한다)")
    return args


def os_address(value: str) -> tuple[str, int]:
    value = value.removeprefix("http://").rstrip("/")
    host, _, port = value.partition(":")
    return host, int(port) if port else 9200


def os_search(conn: http.client.HTTPConnection, path: str, payload: bytes) -> dict:
    """응답을 다 읽고 돌려준다. 200이 아니면 멈춘다."""
    conn.request("POST", path, body=payload, headers={"Content-Type": "application/json"})
    response = conn.getresponse()
    data = response.read()
    if response.status != 200:
        raise RuntimeError(f"OpenSearch {response.status}: {data[:500].decode('utf-8', 'replace')}")
    return json.loads(data)


def time_pg(cur: psycopg.Cursor, sql: str, params: dict, warmup: int, runs: int) -> list[float]:
    for _ in range(warmup):
        cur.execute(sql, params)
        cur.fetchall()
    ms = []
    for _ in range(runs):
        start = time.perf_counter()
        cur.execute(sql, params)
        cur.fetchall()
        ms.append((time.perf_counter() - start) * 1000)
    return ms


def time_os(conn: http.client.HTTPConnection, path: str, payload: bytes, warmup: int, runs: int
            ) -> tuple[list[float], list[int]]:
    for _ in range(warmup):
        os_search(conn, path, payload)
    ms, took = [], []
    for _ in range(runs):
        start = time.perf_counter()
        body = os_search(conn, path, payload)
        ms.append((time.perf_counter() - start) * 1000)
        took.append(body["took"])
    return ms, took


def explain(cur: psycopg.Cursor, sql: str, params: dict) -> str:
    cur.execute("EXPLAIN (ANALYZE, BUFFERS) " + sql, params)
    return "\n".join(row[0] for row in cur.fetchall())


def only_names(cur: psycopg.Cursor, ids: list[int], other: list[int]) -> str:
    """ids에만 있는 상품의 이름을 순위 순서로 3개까지 잇는다."""
    missing = [i for i in ids if i not in set(other)][:3]
    if not missing:
        return ""
    cur.execute(NAMES_SQL, {"ids": missing})
    names = dict(cur.fetchall())
    return " | ".join(names.get(i, f"#{i}") for i in missing)


def compare(cur: psycopg.Cursor, conn: http.client.HTTPConnection, path: str, params: dict,
            payload: bytes
            ) -> dict:
    cur.execute(PG_TOP20, params)
    pg_ids = [row[0] for row in cur.fetchall()]
    cur.execute(PG_COUNT, params)
    pg_total = cur.fetchone()[0]
    hits = os_search(conn, path, payload)["hits"]
    os_ids = [int(hit["_id"]) for hit in hits["hits"]]
    return {
        "pg_total": pg_total,
        "os_total": hits["total"]["value"],
        "os_total_relation": hits["total"]["relation"],
        "overlap20": overlap(pg_ids, os_ids),
        "pg_only": only_names(cur, pg_ids, os_ids),
        "os_only": only_names(cur, os_ids, pg_ids),
    }


def fmt(ms: float) -> str:
    return f"{ms:.2f}"


def cell(text: str) -> str:
    return text.replace("|", "\\|")


def summary_markdown(scale: str, warmup: int, runs: int, rows: list[dict]) -> str:
    lines = [
        f"# 검색 시간 요약 ({scale})",
        "",
        f"검색어마다 워밍업 {warmup}번을 버리고 {runs}번 쟀다. 시간은 왕복 시간(ms)이다. "
        "\"PG 합 p95\"는 같은 차례의 상위 20개 시간과 전체 수 시간을 더한 값들의 p95다. "
        "\"OS took\"은 OpenSearch 응답의 `took`이다.",
        "",
        "| 유형 | 검색어 | PG 건수 | OS 건수 | PG 상위 20 중앙값/p95 | PG 전체 수 중앙값/p95 "
        "| PG 합 p95 | OS 중앙값/p95 | OS took 중앙값 | 겹침 |",
        "|---|---|---:|---:|---:|---:|---:|---:|---:|---:|",
    ]
    for r in rows:
        lines.append(
            f"| {cell(r['type'])} | {cell(r['query'])} | {r['pg_total']} | {r['os_total']} "
            f"| {fmt(r['top20']['median'])} / {fmt(r['top20']['p95'])} "
            f"| {fmt(r['count']['median'])} / {fmt(r['count']['p95'])} "
            f"| {fmt(r['pg_sum']['p95'])} "
            f"| {fmt(r['os']['median'])} / {fmt(r['os']['p95'])} "
            f"| {fmt(r['took']['median'])} | {r['overlap20']} |"
        )
    return "\n".join(lines) + "\n"


def main() -> int:
    args = parse_args()
    queries = read_queries(args.queries)
    if not queries:
        print(f"검색어가 없습니다: {args.queries}", file=sys.stderr)
        return 1
    # 재기 전에 모든 검색어를 바꿔 본다. 못 바꾸는 검색어가 있으면 여기서 멈춘다.
    tsqueries = [to_tsquery(query) for _, query in queries]

    out = Path(args.out)
    out.mkdir(parents=True, exist_ok=True)
    scale = args.scale
    name = f"{scale}-{args.tag}" if args.tag else scale
    os_path = f"/{args.os_index}/_search?request_cache=false"

    host, port = os_address(args.os)
    os_conn = http.client.HTTPConnection(host, port, timeout=120)
    summary_rows: list[dict] = []

    with (
        psycopg.connect(args.pg, autocommit=True, prepare_threshold=None) as pg_conn,
        pg_conn.cursor() as cur,
        open(out / f"timings-{name}.csv", "w", newline="", encoding="utf-8") as timings_file,
        open(out / f"results-{name}.csv", "w", newline="", encoding="utf-8") as results_file,
        open(out / f"explain-{name}.txt", "w", encoding="utf-8") as explain_file,
    ):
        cur.execute("SELECT count(*) FROM products")
        products = cur.fetchone()[0]
        print(f"products {products}", file=sys.stderr)
        if products != EXPECTED_PRODUCTS[scale]:
            print(f"경고: --scale {scale}인데 상품이 {products}개입니다.", file=sys.stderr)

        timings = csv.writer(timings_file)
        timings.writerow(TIMINGS_HEADER)
        results = csv.DictWriter(results_file, fieldnames=RESULTS_HEADER)
        results.writeheader()

        for number, ((kind, query), tsquery) in enumerate(zip(queries, tsqueries), start=1):
            params = {"query": tsquery}
            payload = json.dumps(os_body(query), ensure_ascii=False).encode("utf-8")

            top20_ms = time_pg(cur, PG_TOP20, params, args.warmup, args.runs)
            count_ms = time_pg(cur, PG_COUNT, params, args.warmup, args.runs)
            os_ms, os_took = time_os(os_conn, os_path, payload, args.warmup, args.runs)

            for engine, values in (("pg_top20", top20_ms), ("pg_count", count_ms)):
                for run, ms in enumerate(values, start=1):
                    timings.writerow([scale, kind, query, engine, run, f"{ms:.3f}", ""])
            for run, (ms, took) in enumerate(zip(os_ms, os_took), start=1):
                timings.writerow([scale, kind, query, "os", run, f"{ms:.3f}", took])

            compared = compare(cur, os_conn, os_path, params, payload)
            results.writerow({"scale": scale, "type": kind, "query": query, **compared})

            explain_file.write(f"=== [{kind}] {query}  (tsquery: {tsquery})\n")
            for label, sql in (("PG_TOP20", PG_TOP20), ("PG_COUNT", PG_COUNT)):
                explain_file.write(f"--- {label}\n{explain(cur, sql, params)}\n")
            explain_file.write("\n")

            row = {
                "type": kind,
                "query": query,
                **compared,
                "top20": summarize(top20_ms),
                "count": summarize(count_ms),
                "pg_sum": summarize([a + b for a, b in zip(top20_ms, count_ms)]),
                "os": summarize(os_ms),
                "took": summarize([float(t) for t in os_took]),
            }
            summary_rows.append(row)
            timings_file.flush()
            results_file.flush()
            explain_file.flush()
            print(
                f"[{number}/{len(queries)}] {query}: pg {compared['pg_total']}건 "
                f"합 p95 {fmt(row['pg_sum']['p95'])}ms, os {compared['os_total']}건 "
                f"p95 {fmt(row['os']['p95'])}ms, 겹침 {compared['overlap20']}",
                file=sys.stderr,
            )

    os_conn.close()
    summary_path = out / f"summary-{name}.md"
    summary_path.write_text(summary_markdown(name, args.warmup, args.runs, summary_rows),
                            encoding="utf-8")
    print(f"wrote {out}/{{timings,results,explain,summary}}-{name}.*", file=sys.stderr)
    return 0


if __name__ == "__main__":
    sys.exit(main())
