# Fitory

의류 쇼핑몰을 쓰면서 겪은 불편 세 가지를 개선하는 포트폴리오용 쇼핑몰입니다. 이름은 fit과 history를 합친 것으로, 구매 기록이 곧 내 사이즈 기록이라는 뜻입니다. 상품, 회원, 주문은 모두 가상 데이터입니다.

1. 사이즈 확인: 구매내역의 실측값을 모아 사이즈를 추천하고, 상의 실측값으로 아우터 사이즈도 추천합니다.
2. 옷 겹침: 상품이 얼마나 흔한지 보여 주고 덜 알려진 상품을 찾게 해 줍니다.
3. 할인과 품질: 할인 사유와 품질 근거를 상품 화면에서 보여 줍니다.

현재는 1-A 단계(뼈대와 조회)까지 구현되어 있습니다. 회원가입, 로그인, 회원정보와 배송지 관리, 탈퇴, 상품 목록과 상세(사이즈별 실측표)가 동작합니다.

## 구성

![Fitory 시스템 구성](docs/images/architecture.png)

- 브라우저는 nginx 주소 하나만 상대합니다. nginx가 주소를 보고 member, product, frontend로 나눠 보냅니다.
- Next.js 서버는 화면을 그릴 때 docker 내부망으로 member와 product를 직접 호출하고, 브라우저가 보낸 쿠키를 함께 넘깁니다.
- member와 product는 서로 호출하지 않고, 각자 자기 DB에만 접속할 수 있는 계정을 씁니다.
- 흐리게 그린 부분(order, payment, Kafka)은 다음 단계인 1-B에서 추가할 예정이며 아직 구현되지 않았습니다.

| 폴더 | 내용 |
|---|---|
| `services/member` | 가입, 로그인, 토큰 발급, 회원정보, 배송지, 탈퇴 (Spring Boot) |
| `services/product` | 브랜드, 상품, 사이즈 옵션, 실측값, 재고 (Spring Boot) |
| `frontend` | 화면 (Next.js App Router) |
| `nginx` | 주소별 전달 규칙 |
| `postgres` | 서비스별 DB와 계정을 만드는 초기화 스크립트 |
| `e2e` | 화면 흐름 테스트 (Playwright) |
| `docs/performance` | 성능 측정 기록 |

서비스마다 독립된 Gradle 프로젝트와 독립된 DB를 쓰고, 다른 서비스의 DB에 접근하지 않습니다.

## 실행

Docker가 필요합니다.

```bash
docker compose up -d --build
```

처음 실행하면 DB가 만들어지고 가상 데이터(브랜드 30개, 상품 600개, 회원 201명)가 채워집니다. 서비스가 모두 뜬 뒤 http://localhost:8080 을 엽니다.

| 테스트 계정 | |
|---|---|
| 이메일 | `test@fitory.com` |
| 비밀번호 | `Test1234!` |

데이터를 처음 상태로 되돌리려면 볼륨까지 지우고 다시 띄웁니다.

```bash
docker compose down -v
docker compose up -d --build
```

## 테스트

```bash
# 서비스별 단위, DB 통합, API 테스트 (Testcontainers가 PostgreSQL을 띄운다)
cd services/member && ./gradlew test
cd services/product && ./gradlew test

# 프론트엔드 단위 테스트
cd frontend && npm install && npm run test:unit

# 화면 흐름 테스트 (전체 시스템이 떠 있어야 한다)
cd e2e && npm install && npx playwright install chromium && npx playwright test

# 서비스 하나를 내려도 다른 서비스의 화면이 동작하는지 확인
./scripts/check-isolation.sh
```

## 설정

| 환경 변수 | 기본값 | 설명 |
|---|---|---|
| `SEED_PRODUCT_COUNT` | 600 | 가상 상품 수 |
| `SEED_WRITE_IMAGES` | true | 자리표시 이미지 파일을 만들지 여부 |
| `POSTGRES_PORT` | 5433 | 호스트에 여는 PostgreSQL 포트 |

## 문서

- [API 문서](docs/api.md)
- Swagger: 서버를 띄운 뒤 member는 http://localhost:8081/swagger-ui.html, product는 http://localhost:8082/swagger-ui.html
- [ERD](docs/erd.md)
- [상품 목록 조회: 인덱스 유무 비교](docs/performance/1a-product-list-index.md)
