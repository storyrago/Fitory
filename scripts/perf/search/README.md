# 검색 속도 비교 (PostgreSQL 전문 검색 vs OpenSearch nori)

같은 상품 10만·100만 개로 두 검색의 시간을 잰다. 설계는 `docs/superpowers/specs/2026-12-28-search-engine-comparison-design.md`에 있다.

## 버전

| 무엇 | 버전 |
|---|---|
| PostgreSQL | `postgres:19-alpine` (`shared_buffers=1GB`) |
| OpenSearch | `opensearchproject/opensearch:3.10.1` + `analysis-nori` (힙 `-Xms1g -Xmx1g`) |

두 컨테이너 모두 메모리 한도는 3GB다.

## 띄우기

저장소 루트에서 실행한다.

```bash
docker compose -p fitory-perf -f docker-compose.perf.yml up -d --build --wait
```

- PostgreSQL: `localhost:5434`, 사용자 `postgres`, 비밀번호 `perf_pw`. 컨테이너 안 `/dumps`에 `data/dumps`가 읽기 전용으로 붙는다.
- OpenSearch: `http://localhost:9201` (보안 끔)

기존 개발 환경(`docker-compose.yml`, 5433)과는 따로 뜬다.

## 처음부터 끝까지

저장소 루트에서 차례로 실행한다. 한 규모를 다 재고 나서 다음 규모로 넘어간다. `uv`가 있어야 한다(파이썬 스크립트의 의존성을 알아서 받는다).

아래에서 `PSQL`은 측정용 PostgreSQL 컨테이너 안의 `psql`이다. bash와 zsh 모두에서 되도록 함수로 둔다.

```bash
PSQL() { docker compose -p fitory-perf -f docker-compose.perf.yml exec -T postgres psql -U postgres -d product_db "$@"; }
RAW=docs/performance/search-pg-vs-opensearch-raw
```

### 1. 상품 만들기 (10만 개)

```bash
# 측정용 product_db를 지우고 덤프에서 다시 만든다. 끝줄: products 600
bash scripts/perf/search/restore.sh
# 상품명과 브랜드에 쓸 단어 표
PSQL -f - < scripts/perf/search/vocab.sql
# 상품을 10만 개로 채우고 검색 문서를 다시 만든다
PSQL -v target=100000 -f - < scripts/perf/search/generate.sql | tee $RAW/generate-100k.txt
```

끝에 `brands 500`, `products 100000`, `product_search 100000`, `search_mismatch 0`이 나와야 한다. 난수를 쓰지 않아서 다시 만들어도 `checksum`이 같다.

규모를 바꿀 때는 늘 `restore.sh`부터 다시 한다. 복원 없이 `generate.sql`을 또 실행하면 `perf_original_search already exists` 오류로 멈춘다(앞 규모 위에 덧붙이지 않게 하려는 것이다).

### 2. OpenSearch 색인

```bash
uv run scripts/perf/search/index_opensearch.py | tee $RAW/index-100k.txt
```

인덱스 `products`를 지우고 새로 만들어 모든 상품을 넣는다. 끝에 `indexed 100000`이 나와야 한다. 저장 크기가 맞게 나오도록 끝에서 12초 기다린다.

### 3. 검색어 고르기 (처음 한 번)

`queries.txt`는 이미 고정돼 있다. 다시 고를 때만 한다. 10만 개 상태에서 단어별 문서 수를 뽑아 보고 고른다.

```bash
{ echo "# 단어별 문서 수 (상품 100,000개, word<TAB>ndoc)"
  PSQL -At -F $'\t' -f - < scripts/perf/search/word_stats.sql
  echo; echo "# 브랜드 이름 (번호 순)"
  PSQL -Atc "SELECT name FROM brands ORDER BY id"; } > $RAW/word-stats.txt
```

`queries.txt`의 형식은 `유형<TAB>검색어`다. 유형은 설계서 7.3의 아홉 가지다.

### 4. 측정 (10만 개)

```bash
uv run scripts/perf/search/measure.py --scale 100k
```

검색어마다 워밍업 10번을 버리고 100번 잰다. `$RAW` 아래에 네 파일을 쓴다.

| 파일 | 내용 |
|---|---|
| `timings-100k.csv` | 요청 한 번이 한 줄 (`pg_top20`, `pg_count`, `os`) |
| `results-100k.csv` | 검색어별 건수, 상위 20개 겹침, 한쪽만 찾은 상품 이름 |
| `explain-100k.txt` | PostgreSQL 두 문장의 `EXPLAIN (ANALYZE, BUFFERS)` |
| `summary-100k.md` | 검색어별 중앙값과 p95 표 |

재는 동안에는 이 기기에서 다른 무거운 일을 돌리지 않는다.

### 5. 100만 개로 다시 만들고 잰다

```bash
bash scripts/perf/search/restore.sh
PSQL -f - < scripts/perf/search/vocab.sql
PSQL -v target=1000000 -f - < scripts/perf/search/generate.sql | tee $RAW/generate-1m.txt
uv run scripts/perf/search/index_opensearch.py | tee $RAW/index-1m.txt
uv run scripts/perf/search/measure.py --scale 1m
```

이 기기(Apple M4 Pro)에서 만들기 1분 반, 색인 35~59초, 측정 4분쯤 걸렸다.

### 6. 측정 조건 적기

`$RAW/environment.txt`에 측정일, 기기(`sysctl -n machdep.cpu.brand_string`, 메모리), `docker version`의 서버 버전, 두 이미지 태그, `docker stats --no-stream`의 두 컨테이너 메모리 상한을 적는다.

### 7. 사용자 사전을 넣고 다시 잰다

내장 `nori`가 옷 단어를 잘못 쪼개는 것을 사전으로 고쳤을 때의 결과를 본다. 사전은 DB에 있는 말(속성 검색어, 세부 유형 이름, 브랜드 이름)을 뽑은 `user_dict.txt`다. 다시 뽑을 때만 아래를 실행한다.

```bash
{ echo "# nori 사용자 사전 (한 줄에 한 단어). scripts/perf/search/user_dict.sql로 뽑았다."
  PSQL -At -f - < scripts/perf/search/user_dict.sql; } > scripts/perf/search/user_dict.txt
```

규모마다 상품을 만든 뒤(1번, 5번) 사전을 넣은 인덱스 `products_dict`를 따로 만들어 잰다. `products`는 그대로 남는다.

```bash
uv run scripts/perf/search/index_opensearch.py --index products_dict --user-dict scripts/perf/search/user_dict.txt | tee $RAW/index-100k-dict.txt
uv run scripts/perf/search/measure.py --scale 100k --os-index products_dict --tag dict
```

출력 파일 이름 끝에 `-dict`가 붙는다(`timings-100k-dict.csv` 등). 100만 개는 `100k`를 `1m`으로 바꾼다.

### 테스트

```bash
cd scripts/perf/search && uv run --with pytest pytest -q
```

검색어 변환과 질의 본문을 본다(`9 passed`). DB는 필요 없다.

## 파일

| 파일 | 하는 일 |
|---|---|
| `restore.sh` | 측정용 `product_db`를 지우고 덤프에서 다시 만든다 |
| `vocab.sql` | 수식어 150개, 색 20개, 브랜드 앞말 25개와 뒷말 20개 |
| `generate.sql` | 단어를 조합해 상품을 `target`개로 채우고 검색 문서를 한 번에 만든다 |
| `index.json`, `index_opensearch.py` | OpenSearch 인덱스 설정과 색인 |
| `searchlib.py`, `test_searchlib.py` | 검색어 변환, 질의 본문, 통계와 그 테스트 |
| `measure.py` | 두 엔진에 같은 검색어를 보내 시간과 결과를 잰다 |
| `word_stats.sql`, `queries.txt` | 단어별 문서 수와 고정 검색어 |
| `user_dict.sql`, `user_dict.txt` | nori 사용자 사전에 넣을 단어를 뽑는 질의와 그 결과 |

결과 보고서는 `docs/performance/search-pg-vs-opensearch.md`에 있다.

## 내리기

```bash
# 데이터는 남긴다
docker compose -p fitory-perf -f docker-compose.perf.yml down

# 데이터(볼륨)까지 지운다
docker compose -p fitory-perf -f docker-compose.perf.yml down -v
```
