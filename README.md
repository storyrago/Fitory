# Fitory

의류 쇼핑몰을 쓰면서 겪은 불편 세 가지를 개선하는 포트폴리오용 쇼핑몰입니다. 이름은 fit과 history를 합친 것으로, 구매 기록이 곧 내 사이즈 기록이라는 뜻입니다. 상품, 회원, 주문은 모두 가상 데이터입니다.

1. 사이즈 확인: 구매내역의 실측값을 모아 사이즈를 추천하고, 상의 실측값으로 아우터 사이즈도 추천합니다.
2. 옷 겹침: 상품이 얼마나 흔한지 보여 주고 덜 알려진 상품을 찾게 해 줍니다.
3. 할인과 품질: 할인 사유와 품질 근거를 상품 화면에서 보여 줍니다.

현재는 1-B1 단계까지 구현되어 있습니다. 1-A의 회원과 상품 조회에 더해 장바구니, 주문서, 주문, 주문내역이 동작합니다. 주문은 재고 차감, 결제, 확정이 서비스 세 개에 걸쳐 일어나며, 중간에 실패하면 Temporal 워크플로가 거꾸로 되돌립니다. 결제는 가상 결제이고 설정한 확률로 실패합니다.

## 구성

![Fitory 시스템 구성](docs/images/architecture.png)

- 브라우저는 nginx 주소 하나만 상대합니다. nginx가 주소를 보고 member, product, frontend로 나눠 보냅니다.
- Next.js 서버는 화면을 그릴 때 docker 내부망으로 member와 product를 직접 호출하고, 브라우저가 보낸 쿠키를 함께 넘깁니다.
- member와 product는 서로 호출하지 않고, 각자 자기 DB에만 접속할 수 있는 계정을 씁니다.
- order는 장바구니와 주문을 맡고, 주문 사가를 Temporal 워크플로로 지휘합니다. 상품 가격과 배송지는 product와 member의 내부 주소(`/internal/`)로 묻습니다. 내부 주소는 nginx가 외부에 열지 않습니다.
- product와 payment는 Temporal 작업자로 재고 차감·복구와 결제·결제 취소를 처리합니다. 서비스끼리 직접 부르지 않고 Temporal 서버의 작업 대기열을 거칩니다.
- 그림은 1-A 기준입니다. Kafka는 2단계에서 주문 확정 이벤트를 알리는 데 도입합니다.

| 폴더 | 내용 |
|---|---|
| `services/member` | 가입, 로그인, 토큰 발급, 회원정보, 배송지, 탈퇴 (Spring Boot) |
| `services/product` | 브랜드, 상품, 사이즈 옵션, 실측값, 재고 (Spring Boot) |
| `services/order` | 장바구니, 주문, 주문 워크플로 (Spring Boot, Temporal) |
| `services/payment` | 결제 흉내, 결제 액티비티 (Spring Boot, Temporal. HTTP API 없음) |
| `frontend` | 화면 (Next.js App Router) |
| `nginx` | 주소별 전달 규칙 |
| `postgres` | 서비스별 DB와 계정을 만드는 초기화 스크립트 |
| `e2e` | 화면 흐름 테스트 (Playwright) |
| `docs/performance` | 성능 측정 기록 |

서비스마다 독립된 Gradle 프로젝트와 독립된 DB를 쓰고, 다른 서비스의 DB에 접근하지 않습니다.

## 실행

Docker가 필요합니다. 관리자 계정은 `.env`로 만듭니다.

```bash
cp .env.example .env
docker compose up -d --build
```

처음 실행하면 DB가 만들어지고 가상 데이터(브랜드 30개, 상품 600개, 회원 201명)가 채워집니다. 서비스가 모두 뜬 뒤 http://localhost:8080 을 엽니다.

| 테스트 계정 | |
|---|---|
| 이메일 | `test@fitory.com` |
| 비밀번호 | `Test1234!` |

| 관리자 계정 | |
|---|---|
| 이메일 | `.env`의 `ADMIN_EMAIL` (예시 `admin@fitory.com`) |
| 비밀번호 | `.env`의 `ADMIN_PASSWORD` (예시 `Admin1234!`) |

관리자로 로그인하면 상단에 "관리자" 메뉴가 생기고 취소 신청을 승인하거나 거절할 수 있습니다.

Temporal UI는 http://127.0.0.1:8088 입니다. 주문마다 `place-order-{주문 번호}`, 승인된 취소마다 `cancel-{취소 번호}` 워크플로의 단계와 재시도 기록을 볼 수 있습니다.

결제 흉내는 환경 변수로 바꿀 수 있습니다.

| 변수 | 기본값 | 뜻 |
|---|---|---|
| `PAYMENT_FAILURE_RATE` | `0.1` | 결제 실패 확률 (0~1) |
| `PAYMENT_DELAY_MIN`, `PAYMENT_DELAY_MAX` | `0ms`, `3s` | 결제 지연 범위 |

```bash
PAYMENT_FAILURE_RATE=1 docker compose up -d payment   # 모든 결제를 거절
```

데이터를 처음 상태로 되돌리려면 볼륨까지 지우고 다시 띄웁니다.

```bash
docker compose down -v
docker compose up -d --build
```

## 테스트

```bash
# 서비스별 단위, DB 통합, API, 워크플로 테스트 (Testcontainers가 PostgreSQL을, Temporal 테스트 서버가 프로세스 안에서 뜬다)
cd services/member && ./gradlew test
cd services/product && ./gradlew test
cd services/order && ./gradlew test
cd services/payment && ./gradlew test

# 프론트엔드 단위 테스트
cd frontend && npm install && npm run test:unit

# 화면 흐름 테스트 (전체 시스템이 떠 있어야 한다)
cd e2e && npm install && npx playwright install chromium && npx playwright test
./scripts/e2e-order.sh     # 결제 결과를 고정해 주문 완료와 결제 거절 화면을 확인
./scripts/e2e-cancel.sh    # 결제를 고정해 취소 신청·철회·승인·거절 화면과 환불·재고 합계를 확인

# 장애 확인 (전체 시스템이 떠 있어야 한다)
./scripts/check-isolation.sh   # 서비스 하나를 내려도 다른 화면이 동작하는지
./scripts/check-saga.sh        # 결제 지연, order 재시작, payment 중단에서 돈과 재고가 맞는지
```

`e2e/tests/order.spec.ts`와 `e2e/tests/cancel.spec.ts`는 결제 결과를 고정해야 하므로 `./scripts/e2e-order.sh`, `./scripts/e2e-cancel.sh`로 실행합니다. `npx playwright test --grep-invert "@confirm|@declined|@cancel"`로 나머지만 실행할 수 있습니다.

## 설정

| 환경 변수 | 기본값 | 설명 |
|---|---|---|
| `SEED_PRODUCT_COUNT` | 600 | 가상 상품 수 |
| `SEED_WRITE_IMAGES` | true | 자리표시 이미지 파일을 만들지 여부 |
| `POSTGRES_PORT` | 5433 | 호스트에 여는 PostgreSQL 포트 |

## 주문 사가

```
reserveStock (product)
  ├─ 재고 부족           → 주문 실패
  ├─ 응답 없음(10초)     → 주문 실패 → 재고 복구
  └─ 차감됨
       requestPayment (payment)
         ├─ 거절         → 주문 실패 → 재고 복구
         ├─ 응답 없음(15초) → 주문 실패 → 결제 취소 → 재고 복구
         └─ 승인         → 주문 확정
```

| 상황 | 막는 장치 |
|---|---|
| 처리 도중 order가 죽음 | Temporal이 워크플로 기록으로 멈췄던 곳부터 이어 감 |
| 주문 저장 후 워크플로 시작 전에 order가 죽음 | 5초마다 시작되지 않은 주문을 찾아 시작. 같은 번호의 워크플로는 Temporal이 거절 |
| product나 payment가 응답하지 않음 | 단계별 시간 초과 후 되돌리기 |
| 같은 액티비티가 두 번 실행됨 | 주문 번호별 재고 차감 기록과 결제 기록으로 판단 |
| 결제가 늦게 끝나고 취소가 먼저 처리됨 | 결제 기록에 "결제 전 취소"를 남겨 뒤늦은 결제를 거절 |
| 시간 초과 뒤 결제 승인이 늦게 끝남 | Temporal이 늦은 결과를 버리고, 이미 보낸 결제 취소가 환불 |
| 되돌리기가 계속 실패함 | 끝날 때까지 재시도(최대 1분 간격), 5번째부터 ERROR 로그, Temporal UI에서 확인 |
| 마지막 한 벌을 두 주문이 동시에 삼 | 재고 행 잠금과 "재고 ≥ 수량일 때만 차감" |
| 결제하기를 두 번 누름 | 주문서가 만든 요청 번호의 유일 제약 |

## 주문 취소

확정된 주문을 수량 단위로 취소 신청하고, 관리자가 사유를 보고 승인하거나 거절합니다. 승인 전에는 고객이 철회할 수 있습니다.

```
REQUESTED ─ 관리자 승인 → APPROVED ─ 환불·재고 복구 → COMPLETED
          ├ 관리자 거절 → REJECTED
          └ 고객 철회   → WITHDRAWN
```

승인하면 `cancel-{취소 번호}` 워크플로가 시작됩니다.

```
refundPayment (payment)            ← 환불액이 0이면 건너뜀
  → restoreStockForCancellation (product)
  → markCancellationCompleted (order)   ← 전부 취소되면 주문 CANCELLED
```

환불액은 "지금까지 받은 돈 − 취소 후 받아야 할 돈"입니다. 무료배송 주문이 부분 취소로 50,000원 아래로 내려가면 배송비 3,000원을 빼고 돌려줍니다. 나눠 취소해도 환불액의 합은 결제액과 같습니다.

| 상황 | 막는 장치 |
|---|---|
| 같은 수량을 두 번 신청 | 주문 행 잠금과 신청 가능 수량 검사 |
| 한 주문에 취소 두 건이 동시에 진행 | 주문 행 잠금, 부분 유일 인덱스 |
| 승인과 철회(또는 거절)가 동시에 옴 | 주문 행 잠금 뒤 REQUESTED인지 확인. 먼저 바꾼 쪽만 성공 |
| 승인 뒤 워크플로 시작 실패 | workflow_started와 복구 스케줄러(5초) |
| 환불이나 복구 액티비티가 재시도로 두 번 실행 | 취소 번호를 기본 키로 한 환불·복구 기록 |
| 환불 합계가 결제액을 넘음 | payment의 합계 검사. 재시도하지 않는 실패로 끝내고 ERROR 로그 |
| payment나 product가 꺼져 있음 | 끝날 때까지 재시도. 취소 건은 APPROVED로 남고 화면은 "취소 처리 중" |

## 문서

- [API 문서](docs/api.md)
- Swagger: 서버를 띄운 뒤 member는 http://localhost:8081/swagger-ui.html, product는 http://localhost:8082/swagger-ui.html, order는 http://localhost:8083/swagger-ui.html
- [ERD](docs/erd.md)
- [상품 목록 조회: 인덱스 유무 비교](docs/performance/1a-product-list-index.md)
