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

## 내리기

```bash
# 데이터는 남긴다
docker compose -p fitory-perf -f docker-compose.perf.yml down

# 데이터(볼륨)까지 지운다
docker compose -p fitory-perf -f docker-compose.perf.yml down -v
```
