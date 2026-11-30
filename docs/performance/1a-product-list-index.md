# 상품 목록 조회: 인덱스 유무 비교

## 측정 조건

- 측정일: 2026-11-30
- PostgreSQL 19.0, docker 컨테이너, Apple M4 Pro, 메모리 24GB
- 상품 100,000개(상의 41,666개, 그중 판매 중 40,625개), 사이즈 옵션 438,273개, 시드 난수 기준값 20261130
- 조회 조건: category = 'TOP', status = 'ON_SALE', 한 페이지 20개
- 인덱스: (category, status, created_at), (category, status, sale_price), (category, status, discount_rate)
- "인덱스 없음"은 위 세 인덱스를 트랜잭션 안에서 삭제하고 측정한 뒤 되돌린 것이다
- 측정 전에 `ANALYZE`로 모든 테이블의 통계를 갱신했다
- 스크립트: `scripts/perf/index-comparison.sql`, 원본 출력: `1a-product-list-index-raw.txt`
- 두 번 실행해 두 번째 결과를 기록했다
- 조회 1~5는 `JdbcProductQueryRepository`가 실행하는 SQL과 같다. 6, 7은 아직 코드에 반영하지 않은 개선안이다

## 결과

| 조회 | 인덱스 있음 (ms) | 인덱스 없음 (ms) | 인덱스 있음의 계획 | 인덱스 없음의 계획 |
|---|---|---|---|---|
| 1. 최신순 1페이지 | 0.245 | 9.800 | Index Scan Backward using products_latest_idx, Incremental Sort | Seq Scan, Sort |
| 2. 낮은 가격순 1페이지 | 0.234 | 9.229 | Index Scan using products_price_idx, Incremental Sort | Seq Scan, Sort |
| 3. 할인율순 1페이지 | 0.316 | 9.144 | Index Scan Backward using products_discount_idx, Incremental Sort | Seq Scan, Sort |
| 4. 최신순 1500페이지 | 116.893 | 110.514 | Index Scan Backward using products_latest_idx, Incremental Sort | Parallel Seq Scan, Sort |
| 5. 전체 상품 수 | 2.545 | 6.238 | Index Only Scan using products_discount_idx | Seq Scan |
| 6. 개선안: 최신순 1페이지 | 0.245 | 6.345 | Index Scan Backward using products_latest_idx, Incremental Sort | Parallel Seq Scan, Sort |
| 7. 개선안: 최신순 1500페이지 | 9.892 | 13.595 | Index Scan Backward using products_latest_idx, Incremental Sort | Seq Scan, Sort |

## 해석

**1~3. 첫 페이지는 인덱스가 있을 때 0.2~0.3ms, 없을 때 9~10ms다.**
인덱스가 있으면 정렬된 순서로 앞에서부터 읽다가 20개가 차면 멈춘다. 최신순에서 products를 읽은 행은 21개다. 인덱스가 없으면 조건에 맞는 40,625개를 모두 읽고 정렬한 뒤 20개를 고른다.

할인율순은 같은 할인율을 가진 상품이 많아서 인덱스로 250개를 읽은 뒤 번호로 다시 정렬한다. 최신순이나 가격순(21~23개)보다 많이 읽지만 여전히 1ms 미만이다.

**4. 깊은 페이지에서는 인덱스가 도움이 되지 않았다(116.9ms 대 110.5ms).**
OFFSET 29,980은 앞의 29,980개를 건너뛰는 것이 아니라 읽고 버리는 것이다. 인덱스로 products 30,001개를 읽는 데는 8.7ms밖에 걸리지 않았다. 시간의 대부분은 대표 이미지 조회와 품절 여부 계산이다. 이 두 하위 조회가 버려질 행에 대해서도 실행되어 각각 30,000번 돌았다(원본 출력의 `loops=30000`). 인덱스가 있든 없든 이 비용은 같다.

**5. 전체 상품 수는 인덱스가 있을 때 2.5ms, 없을 때 6.2ms다.**
인덱스에 category와 status가 모두 들어 있어서 테이블을 읽지 않고 인덱스만 읽어 센다(Index Only Scan). 그래도 40,625개를 모두 세야 하므로 첫 페이지 조회보다 10배쯤 느리다. 목록 API는 호출마다 이 조회를 함께 실행하므로, 첫 페이지 응답 시간에서는 목록보다 개수 세기가 더 큰 몫을 차지한다.

**6, 7. 개선안: 한 페이지에 들어갈 20개를 먼저 고른 뒤에 대표 이미지와 품절 여부를 계산한다.**
하위 조회가 20번만 실행된다. 1500페이지가 116.9ms에서 9.9ms로 줄었다. 첫 페이지는 차이가 없다(0.245ms).

## 측정하면서 알게 된 것

**대량으로 넣은 직후에는 통계가 없어서 계획이 나빠진다.**
처음 측정했을 때는 스크립트가 products 테이블의 통계만 갱신했다. 그때 최신순 1페이지는 인덱스가 있어도 131.7ms였다. 사이즈 옵션과 재고 테이블의 통계가 없어서, PostgreSQL이 품절 여부를 상품마다 인덱스로 확인하지 않고 사이즈 옵션 438,273개와 재고 전체를 읽어 해시로 만드는 계획을 골랐기 때문이다. 모든 테이블에 `ANALYZE`를 실행한 뒤 같은 조회가 0.245ms가 됐다. 이 첫 측정의 출력은 원본 파일에 남아 있지 않다.

평소에는 autovacuum이 통계를 갱신하지만 대량 입력 직후에는 그 전에 조회가 들어올 수 있다.

## 다음에 볼 것

- 개선안(6, 7)을 `JdbcProductQueryRepository.findPage`에 반영한다. 깊은 페이지의 응답 시간이 줄어든다.
- 시드 입력이 끝난 뒤 `ANALYZE`를 실행한다.
- 전체 상품 수 조회는 상품이 더 늘어나면 목록 조회보다 느려진다. 그때는 개수를 캐시하거나 "다음 페이지가 있는가"만 확인하는 방식으로 바꾸는 것을 검토한다.
- OFFSET 방식은 개선안에서도 건너뛸 행을 인덱스로 읽는다(1500페이지에서 30,001개). 더 깊은 페이지가 필요해지면 "이 상품 다음부터"로 이어 읽는 방식을 검토한다.
