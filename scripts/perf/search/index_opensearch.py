# /// script
# requires-python = ">=3.12"
# dependencies = ["psycopg[binary]>=3.2"]
# ///
"""측정용 PostgreSQL의 상품을 OpenSearch 인덱스 `products`에 색인한다.

인덱스를 지우고 새로 만들기 때문에 몇 번을 돌려도 상품 수만큼만 들어간다.
끝에 `indexed <수>`, `index_seconds <초>`, `store_bytes <바이트>`를 찍는다.
"""

import argparse
import http.client
import json
import sys
import time
from pathlib import Path

import psycopg

INDEX = "products"
BATCH = 5000
INDEX_JSON = Path(__file__).with_name("index.json")

# words는 V7__add_product_search.sql의 refresh_product_search가 가중치 B에 넣는 하위 질의와 같다.
# created_at은 열의 타입과 상관없이 같은 값이 되도록 밀리초 숫자로 보낸다.
SELECT_PRODUCTS = """
SELECT p.id,
       p.name || ' ' || b.name AS name_brand,
       coalesce((
           SELECT string_agg(w.word, ' ')
           FROM search_words w
           WHERE (w.code_type = 'SUB_TYPE' AND w.code = p.sub_type)
              OR (w.code_type = CASE WHEN p.category = 'BOTTOM' THEN 'FIT_BOTTOM' ELSE 'FIT_UPPER' END
                  AND w.code = p.fit)
              OR (w.code_type = 'THICKNESS' AND w.code = p.thickness)
              OR (w.code_type = 'FIBER'
                  AND w.code IN (SELECT m.fiber FROM product_materials m WHERE m.product_id = p.id))
              OR (w.code_type = 'SEASON'
                  AND w.code IN (SELECT s.season FROM product_seasons s WHERE s.product_id = p.id))), '') AS words,
       p.status,
       (extract(epoch FROM p.created_at) * 1000)::bigint AS created_at
FROM products p
JOIN brands b ON b.id = p.brand_id
ORDER BY p.id
"""


def fail(message: str) -> None:
    print(message, file=sys.stderr)
    sys.exit(1)


def request(conn, method, path, body=None, content_type="application/json", ok=(200,)):
    """요청을 보내고 (상태 코드, JSON 응답)을 돌려준다. `ok`에 없는 상태 코드면 끝낸다."""
    headers = {"Content-Type": content_type} if body is not None else {}
    conn.request(method, path, body=body, headers=headers)
    response = conn.getresponse()
    raw = response.read()
    if response.status not in ok:
        fail(f"{method} {path} -> {response.status}: {raw.decode('utf-8', 'replace')[:1000]}")
    return response.status, json.loads(raw)


def send_bulk(conn, rows) -> None:
    lines = []
    for product_id, name_brand, words, status, created_at in rows:
        lines.append(json.dumps({"index": {"_id": str(product_id)}}))
        lines.append(json.dumps({
            "product_id": product_id,
            "name_brand": name_brand,
            "words": words,
            "status": status,
            "created_at": created_at,
        }, ensure_ascii=False))
    body = ("\n".join(lines) + "\n").encode("utf-8")
    _, result = request(conn, "POST", f"/{INDEX}/_bulk", body, "application/x-ndjson")
    if result["errors"]:
        first = next(item["index"] for item in result["items"] if "error" in item["index"])
        fail(f"bulk error: {json.dumps(first, ensure_ascii=False)}")


def main() -> None:
    parser = argparse.ArgumentParser(description="측정용 상품을 OpenSearch에 색인한다 (인덱스를 지우고 새로 만든다).")
    parser.add_argument("--pg", default="postgresql://postgres:perf_pw@localhost:5434/product_db",
                        help="PostgreSQL 연결 문자열")
    parser.add_argument("--os", default="localhost:9201", dest="opensearch",
                        help="OpenSearch 주소 (호스트:포트)")
    args = parser.parse_args()

    index_body = INDEX_JSON.read_bytes()
    # forcemerge가 100만 개에서 오래 걸릴 수 있어 넉넉히 기다린다
    conn = http.client.HTTPConnection(args.opensearch, timeout=3600)

    request(conn, "DELETE", f"/{INDEX}", ok=(200, 404))

    started = time.perf_counter()
    request(conn, "PUT", f"/{INDEX}", index_body)

    sent = 0
    with psycopg.connect(args.pg) as pg:
        pg.read_only = True
        with pg.cursor(name="perf_products") as cursor:
            cursor.execute(SELECT_PRODUCTS)
            while rows := cursor.fetchmany(BATCH):
                send_bulk(conn, rows)
                sent += len(rows)

    request(conn, "POST", f"/{INDEX}/_refresh")
    request(conn, "POST", f"/{INDEX}/_forcemerge?max_num_segments=1")
    seconds = time.perf_counter() - started

    # refresh_interval이 -1이라 합치기 전 세그먼트를 검색기가 계속 잡고 있다.
    # 한 번 더 refresh해야 옛 세그먼트가 지워져 세그먼트 수와 저장 크기가 맞게 나온다.
    request(conn, "POST", f"/{INDEX}/_refresh")

    _, count = request(conn, "GET", f"/{INDEX}/_count")
    _, stats = request(conn, "GET", f"/{INDEX}/_stats/store")
    conn.close()

    indexed = count["count"]
    print(f"indexed {indexed}")
    print(f"index_seconds {seconds:.1f}")
    print(f"store_bytes {stats['indices'][INDEX]['primaries']['store']['size_in_bytes']}")
    if indexed != sent:
        fail(f"count mismatch: sent {sent}, indexed {indexed}")


if __name__ == "__main__":
    main()
