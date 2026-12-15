# API 문서

1-A 단계의 API, 2-A 단계의 사이즈 API, 3-A 단계의 후기 API입니다. 모든 주소는 nginx(`http://localhost:8080`)를 거칩니다. 응답 예시는 시드 데이터로 띄운 서버에서 실제로 받은 값입니다(회원가입 응답의 번호만 예시입니다).

## 공통

### 인증

- 로그인하면 서버가 `access_token` 쿠키를 내려 줍니다. 값은 RS256으로 서명한 JWT이고 유효 시간은 2시간입니다.
- 쿠키 설정은 `HttpOnly`, `SameSite=Lax`, `Path=/`입니다.
- "로그인 필요"로 표시한 API는 이 쿠키가 있어야 합니다. 없거나 만료됐거나 탈퇴한 회원의 것이면 401 `LOGIN_REQUIRED`로 응답합니다.
- 회원정보와 배송지 API는 주소에 회원 번호를 받지 않습니다. 쿠키의 토큰에 든 회원 번호를 씁니다.

### 오류 응답

모든 오류는 같은 형식입니다. `fieldErrors`는 특정 입력란에 대한 오류가 있을 때만 채워집니다.

```json
{
  "code": "EMAIL_ALREADY_EXISTS",
  "message": "이미 가입된 이메일입니다.",
  "fieldErrors": [
    { "field": "email", "message": "이미 가입된 이메일입니다." }
  ]
}
```

| 상태 코드 | code | 경우 |
|---|---|---|
| 400 | `INVALID_INPUT` | 입력값이 규칙에 맞지 않음 |
| 400 | `WRONG_CURRENT_PASSWORD` | 회원정보 수정이나 탈퇴에서 현재 비밀번호가 틀림 |
| 401 | `LOGIN_REQUIRED` | 로그인이 필요하거나 만료됨 |
| 401 | `LOGIN_FAILED` | 로그인 시 이메일 또는 비밀번호가 틀림. 어느 쪽이 틀렸는지는 알려 주지 않음 |
| 404 | `NOT_FOUND` | 없는 상품, 없는 배송지, 남의 배송지 |
| 409 | `EMAIL_ALREADY_EXISTS` | 이미 가입된 이메일 |

서비스가 내려가 있으면 nginx가 502 또는 504로 응답하며, 이때 본문은 위 형식이 아닙니다.

### 요청 번호

nginx가 요청마다 고유 번호를 만들어 `X-Request-Id` 헤더로 서비스에 넘기고, 응답에도 같은 헤더가 붙습니다. 서비스의 로그에서 이 번호로 한 요청의 기록을 찾을 수 있습니다.

## 회원 (member 서비스)

<img width="1084" height="713" alt="image" src="https://github.com/user-attachments/assets/dd677e45-6e16-4512-b18b-8fe57c73b11d" />


### POST /api/members

회원가입.

```json
{
  "email": "user@example.com",
  "password": "Test1234!",
  "name": "홍길동",
  "phone": "01012345678",
  "termsAgreed": true
}
```

| 입력 | 규칙 |
|---|---|
| email | 이메일 형식. 대소문자를 구분하지 않음 |
| password | 8자 이상 64자 이하. 영문, 숫자, 특수문자를 각각 하나 이상 포함 |
| name | 50자 이하 |
| phone | 숫자 10~11자리 |
| termsAgreed | true여야 함 |

응답 201:

```json
{ "id": 202 }
```

오류: 400 `INVALID_INPUT`, 409 `EMAIL_ALREADY_EXISTS`

### GET /api/members/email-availability?email=

응답 200:

```json
{ "available": false }
```

### POST /api/auth/login

```json
{ "email": "test@fitory.com", "password": "Test1234!" }
```

응답 204. 본문은 없고 쿠키가 내려옵니다.

```
Set-Cookie: access_token=eyJhbGciOiJS...; Path=/; Max-Age=7200; HttpOnly; SameSite=Lax
```

오류: 401 `LOGIN_FAILED`

### POST /api/auth/logout

응답 204. 쿠키를 지웁니다.

```
Set-Cookie: access_token=; Path=/; Max-Age=0; HttpOnly; SameSite=Lax
```

### GET /api/members/me

응답 200:

```json
{
  "id": 1,
  "email": "test@fitory.com",
  "name": "테스트회원",
  "phone": "01012345678",
  "createdAt": "2026-01-01T00:00:00Z"
}
```

### PATCH /api/members/me

이름, 휴대폰 번호, 비밀번호를 바꿉니다. 이메일은 바꿀 수 없습니다. `newPassword`를 생략하거나 비우면 비밀번호는 그대로입니다.

```json
{
  "currentPassword": "Test1234!",
  "name": "김영희",
  "phone": "01099998888",
  "newPassword": "Changed5678!"
}
```

응답 200: 바뀐 회원 정보(`GET /api/members/me`와 같은 형식)

오류: 400 `INVALID_INPUT`, 400 `WRONG_CURRENT_PASSWORD`(`fieldErrors`의 field는 `currentPassword`)

### DELETE /api/members/me

탈퇴. 이메일, 이름, 휴대폰 번호, 비밀번호 해시를 비우고 배송지를 모두 지웁니다. 회원 행과 번호는 남습니다. 탈퇴한 이메일로 다시 가입할 수 있습니다.

```json
{ "currentPassword": "Test1234!" }
```

응답 204. 쿠키를 지웁니다.

오류: 400 `WRONG_CURRENT_PASSWORD`

### 배송지

요청 본문(추가와 수정이 같습니다):

```json
{
  "label": "집",
  "recipient": "테스트회원",
  "phone": "01012345678",
  "zipcode": "04524",
  "address1": "서울시 중구 세종대로 110",
  "address2": "101호"
}
```

`address2`는 생략할 수 있습니다. `phone`은 숫자 10~11자리입니다.

응답 항목:

```json
{
  "id": 7,
  "label": "집",
  "recipient": "테스트회원",
  "phone": "01012345678",
  "zipcode": "04524",
  "address1": "서울시 중구 세종대로 110",
  "address2": "101호",
  "defaultAddress": true
}
```

| 메서드와 주소 | 응답 | 동작 |
|---|---|---|
| GET `/api/members/me/addresses` | 200, 항목 배열 | 기본 배송지가 먼저, 그다음 최근에 만든 순서 |
| POST `/api/members/me/addresses` | 201, 항목 | 회원의 첫 배송지는 자동으로 기본 배송지가 됨 |
| PUT `/api/members/me/addresses/{id}` | 200, 항목 | 기본 지정 여부는 바뀌지 않음 |
| DELETE `/api/members/me/addresses/{id}` | 204 | 기본 배송지를 삭제하면 남은 것 중 가장 최근에 만든 것이 기본이 됨 |
| PUT `/api/members/me/addresses/{id}/default` | 204 | 기존 기본 배송지의 지정은 해제됨 |

오류: 400 `INVALID_INPUT`, 404 `NOT_FOUND`(없는 번호이거나 다른 회원의 배송지)

## 상품 (product 서비스)

모두 로그인 없이 호출할 수 있습니다.

<img width="1098" height="239" alt="image" src="https://github.com/user-attachments/assets/82ca267f-f5c3-4f40-a487-60b0e6c5d05d" />


### GET /api/categories

응답 200 (일부만 표시):

```json
[
  {
    "code": "TOP",
    "name": "상의",
    "subTypes": [
      { "code": "SHORT_SLEEVE_TEE", "name": "반팔티" },
      { "code": "LONG_SLEEVE_TEE", "name": "긴팔티" }
    ]
  }
]
```

카테고리는 `TOP`(상의), `OUTER`(아우터), `BOTTOM`(하의) 세 개이고 세부 유형은 모두 17개입니다.

### GET /api/products

| 이름 | 값 | 설명 |
|---|---|---|
| category | `TOP`, `OUTER`, `BOTTOM` | q나 brandId가 없으면 필수 |
| subType | 세부 유형 코드 | 선택. category와 함께만 쓴다. category에 속하지 않는 값이면 400 |
| brandId | 브랜드 번호 | 선택. 숫자가 아니면 400 |
| q | 검색어 | 선택. 앞뒤 공백을 뺀 50자, 공백으로 나눈 단어 5개까지. 단어마다 앞부분이 맞으면 되고 모든 단어가 맞아야 한다. 기호는 단어를 나누는 자리로 본다. 글자·숫자가 없으면 400 |
| sort | `latest`, `price_asc`, `price_desc`, `discount_desc`, `sales_desc`, `rating_desc`, `wish_desc`, `relevance` | 기본값은 q가 있으면 `relevance`, 없으면 `latest`. 가격순은 판매가 기준. `sales_desc`는 최근 30일 판매량 내림차순, 같으면 번호 오름차순. `rating_desc`는 보정 평점 = (별점 합 + C × m) ÷ (후기 수 + m) 내림차순. C는 전체 평균, m은 후기 수 중앙값이고 5분마다 다시 계산한다. 후기가 없는 상품은 C로 친다. 같으면 후기 많은순, 번호순. `wish_desc`는 찜 수 내림차순, 같으면 최신순. `relevance`는 검색어와 맞는 정도이고 상품명·브랜드명에 맞으면 소재·계절 등 속성에 맞는 것보다 위다. q가 있을 때만 쓴다 |
| page | 1 이상의 정수 | 기본값 1. 한 페이지는 20개 |

- 판매 중인 상품만 나옵니다. 전 사이즈가 품절인 상품은 나오고 `soldOut`이 true입니다.
- 정렬 값이 같은 상품은 번호로 순서를 고정합니다. 페이지를 넘겨도 순서가 흔들리지 않습니다.
- 전체 페이지 수를 넘는 page에는 빈 목록과 `totalPages`를 응답합니다.

요청 예: `GET /api/products?category=TOP&sort=price_asc&page=1`

응답 200 (items는 하나만 표시):

```json
{
  "items": [
    {
      "id": 75,
      "brandId": 3,
      "brandName": "코튼 웍스",
      "name": "빈티지 레귤러 긴팔티 00075",
      "mainImage": "/images/products/75/main.svg",
      "listPrice": 35000,
      "discountRate": 68,
      "salePrice": 11200,
      "soldOut": true,
      "status": "ON_SALE",
      "ratingAverage": 4.2,
      "reviewCount": 11,
      "wishCount": 12,
      "wished": false
    }
  ],
  "totalCount": 244,
  "totalPages": 13,
  "page": 1
}
```

| 항목 | 설명 |
|---|---|
| brandId | 브랜드 번호. 브랜드 페이지 링크에 쓴다 |
| status | 판매 상태. 이 API는 판매 중인 상품만 주므로 늘 ON_SALE이다 |
| ratingAverage | 별점 평균, 소수 첫째 자리. 후기가 없으면 null. review가 보낸 사본이라 후기를 쓴 뒤 몇 초 늦을 수 있다 |
| reviewCount | 숨기지 않은 후기 수 |
| wishCount | 지금 찜해 둔 사람 수 |
| wished | 로그인한 회원이 찜했는지. 비로그인이면 false |

오류 400 `INVALID_INPUT` 예 (`page=0`):

```json
{
  "code": "INVALID_INPUT",
  "message": "페이지는 1 이상의 정수여야 합니다.",
  "fieldErrors": [
    { "field": "page", "message": "페이지는 1 이상의 정수여야 합니다." }
  ]
}
```

### GET /api/products/{id}

판매 중지 상품도 200으로 응답하며 `status`가 `STOPPED`입니다. 없는 번호는 404입니다.

응답 200 (images, sizes, stocks는 일부만 표시):

```json
{
  "id": 1,
  "name": "모던 오버 반팔티 00001",
  "description": "모던 오버 반팔티 00001의 가상 상세 설명입니다.",
  "category": "TOP",
  "categoryName": "상의",
  "subType": "SHORT_SLEEVE_TEE",
  "subTypeName": "반팔티",
  "fit": "OVER",
  "fitName": "오버",
  "listPrice": 56000,
  "discountRate": 48,
  "salePrice": 29120,
  "status": "ON_SALE",
  "brand": { "id": 1, "name": "노던 웍스" },
  "images": [
    { "type": "MAIN", "path": "/images/products/1/main.svg" }
  ],
  "sizeChart": {
    "items": [
      { "code": "TOTAL_LENGTH", "name": "총장" },
      { "code": "SHOULDER", "name": "어깨너비" },
      { "code": "CHEST", "name": "가슴단면" },
      { "code": "SLEEVE", "name": "소매길이" }
    ],
    "sizes": [
      {
        "variantId": 1,
        "label": "S",
        "values": { "TOTAL_LENGTH": 69.0, "SHOULDER": 51.0, "CHEST": 57.5, "SLEEVE": 21.5 }
      }
    ]
  },
  "stocks": [
    { "variantId": 1, "label": "S", "status": "AVAILABLE", "remaining": null },
    { "variantId": 2, "label": "M", "status": "AVAILABLE", "remaining": null }
  ],
  "thickness": "MEDIUM",
  "sheerness": "NONE",
  "stretch": "SLIGHT",
  "hasLining": null,
  "materials": [
    { "fiber": "COTTON", "percent": 80 },
    { "fiber": "POLYESTER", "percent": 20 }
  ],
  "seasons": ["SPRING", "SUMMER"],
  "wishCount": 12,
  "wished": false
}
```

| 항목 | 설명 |
|---|---|
| `salePrice` | `listPrice * (100 - discountRate) / 100`. 원 미만은 버림. DB가 계산함 |
| `fit` | `SLIM`, `REGULAR`, `SEMI_OVER`, `OVER`. `fitName`은 하의일 때 슬림, 스트레이트, 세미와이드, 와이드로 표시 |
| `images[].type` | `MAIN`, `SUB`, `DETAIL` |
| `sizeChart.items` | 사이즈표의 열. 세부 유형마다 다름. 상의와 아우터는 총장, 어깨너비, 가슴단면, 소매길이(베스트는 소매길이 없음). 하의는 총장, 허리단면, 엉덩이단면, 허벅지단면, 밑위, 밑단단면 |
| `sizeChart.sizes[].values` | 실측값. 단위는 cm |
| `stocks[].status` | 재고가 0이면 `SOLD_OUT`, 1~5이면 `LOW`, 6 이상이면 `AVAILABLE` |
| `stocks[].remaining` | `LOW`일 때만 남은 수량. 그 외에는 null |
| `thickness` | 두께감. `THIN`, `MEDIUM`, `THICK`. 값이 없으면 null |
| `sheerness` | 비침. `NONE`, `SLIGHT`, `SHEER`. 값이 없으면 null |
| `stretch` | 신축성. `NONE`, `SLIGHT`, `GOOD`. 값이 없으면 null |
| `hasLining` | 안감 여부. 아우터만 값이 있고 그 밖은 null |
| `materials` | 혼용률. 비율 내림차순. `fiber`는 `COTTON`, `POLYESTER`, `NYLON`, `WOOL`, `ACRYLIC`, `RAYON`, `LINEN`, `POLYURETHANE`, `CASHMERE`, `MODAL`. 값이 없으면 빈 배열 |
| `wishCount` | 지금 찜해 둔 사람 수 |
| `wished` | 로그인한 회원이 찜했는지. 비로그인이면 false |
| `seasons` | 상품의 계절. 봄(3~5월) `SPRING`, 여름(6~8월) `SUMMER`, 가을(9~11월) `FALL`, 겨울(12~2월) `WINTER` 순서. 값이 없으면 빈 배열 |

### GET /api/products/{id}/price-insight

할인 사유로 보이는 점과 가격 이력입니다. 가격·재고·판매 기록으로 추정한 값이며 판매사가 밝힌 할인 이유가 아닙니다. 기준과 출처는 README의 "할인 사유"에 있습니다. 없는 번호는 404입니다.

응답 200:

```json
{
  "evaluated": true,
  "reasons": [
    {"kind": "OFF_SEASON", "productSeasons": ["SPRING", "SUMMER"], "currentSeason": "WINTER"},
    {"kind": "OVERSTOCK", "stock": 240, "sold30Days": 45, "daysOfSupply": 160, "compareDays": 79, "compareSeason": "WINTER"},
    {"kind": "BROKEN_SIZES", "soldOut": ["M", "L"], "available": ["S", "XL"]},
    {"kind": "LONG_DISCOUNT", "windowDays": 90, "fullPriceDays": 12}
  ],
  "priceHistory": [
    {"from": "2026-03-02", "to": "2026-10-23", "listPrice": 59000, "discountRate": 0, "salePrice": 59000},
    {"from": "2026-10-23", "to": null, "listPrice": 59000, "discountRate": 30, "salePrice": 41300}
  ]
}
```

| 항목 | 설명 |
|---|---|
| `evaluated` | 판매 중이고 할인 중이고 한 사이즈라도 재고가 있으면 true. false면 `reasons`는 빈 배열 |
| `reasons[].kind` | `OFF_SEASON` 시즌 지남, `OVERSTOCK` 재고 정리, `BROKEN_SIZES` 사이즈 빠짐, `LONG_DISCOUNT` 상시 할인. 이 순서로 나옴 |
| `OFF_SEASON` | `productSeasons` 상품 계절, `currentSeason` 지금 계절 |
| `OVERSTOCK` | `stock` 남은 재고, `sold30Days` 최근 30일 판매, `daysOfSupply` 그 속도로 며칠분인지(판매가 0이면 null), `compareDays` 비교 일수, `compareSeason` 비교 일수를 잰 마지막 계절(사계절 상품이거나 계절 밖이면 null) |
| `BROKEN_SIZES` | `soldOut` 품절 사이즈, `available` 남은 사이즈. 사이즈 순서 |
| `LONG_DISCOUNT` | `windowDays` 본 기간(최대 90일), `fullPriceDays` 그중 정가로 판 날 |
| `priceHistory` | 출시부터 지금까지 가격 구간. 날짜는 서울 기준. `to`는 다음 가격이 시작한 날(포함하지 않음), 지금 가격은 null |

### PUT /api/products/{id}/wish, DELETE /api/products/{id}/wish

로그인 필요. 찜하기와 풀기. 이미 찜했는데 PUT, 찜하지 않았는데 DELETE도 성공이다(두 번 눌러도 결과가 같다).

```json
{ "wished": true, "wishCount": 12 }
```

| 상태 | code | 경우 |
|---|---|---|
| 400 | PRODUCT_NOT_ON_SALE | 판매 정지 상품을 찜함(풀기는 된다) |
| 401 | LOGIN_REQUIRED | 비로그인, 토큰 만료 |
| 404 | PRODUCT_NOT_FOUND | 없는 상품 |

찜 줄이 실제로 생기거나 지워졌을 때만 `wishlist-events`에 `WISH_ADDED`·`WISH_REMOVED`를 보낸다(키는 상품 번호). ranking이 받아 "이건 어때요?" 관심 점수에 넣는다.

### GET /api/me/wishes?page=

로그인 필요. 내가 찜한 상품을 최근 찜한 순으로 한 페이지 20개 준다. 응답은 `GET /api/products`와 같은 모양이다. 판매가 멈춘 상품도 `status: "STOPPED"`로 넣는다.

### GET /api/brands/{id}

로그인 없이 호출한다. 브랜드 페이지 머리말에 쓴다. 상품은 `GET /api/products?brandId=`로 받는다.

```json
{ "id": 1, "name": "노던 웍스" }
```

| 상태 | code | 경우 |
|---|---|---|
| 404 | BRAND_NOT_FOUND | 없는 브랜드 |

## 사이즈 (size 서비스)

사이즈 추천과 그 입력(평소 사이즈, 기준 옷, 근소할 때의 선호)입니다. 계산 방식은 README의 "사이즈 추천"에 있습니다. 추천을 뺀 나머지는 로그인 필요입니다. 오류 형식은 위와 같고, size 서비스의 code는 아래와 같습니다.

| 상태 코드 | code | 경우 |
|---|---|---|
| 400 | `INVALID_INPUT` | 입력값이 규칙에 맞지 않음(사이즈표에 없는 라벨, 표기와 라벨 중 하나만 보냄 등) |
| 401 | `LOGIN_REQUIRED` | 로그인이 필요하거나 만료됨 |
| 404 | `PRODUCT_NOT_FOUND` | 추천을 요청한 상품이 없음 |
| 404 | `GARMENT_NOT_FOUND` | 없는 기준 옷이거나 남의 기준 옷 |
| 503 | `DEPENDENCY_UNAVAILABLE` | 추천 계산 중 product 서비스가 응답하지 않음. 상품 화면은 추천 카드에만 "추천을 불러오지 못했습니다"를 보여 줌 |

### GET /api/sizes/profile

로그인 필요. 내 평소 사이즈입니다. 입력한 적이 없으면 모든 값이 null입니다.

응답 200:

```json
{ "topSystem": "KR_TOP_LETTER", "topLabel": "L", "bottomSystem": "KR_BOTTOM_INCH", "bottomLabel": "32", "usualFit": null }
```

| 항목 | 설명 |
|---|---|
| `topSystem` | `KR_TOP_LETTER`(M·L·XL) 또는 `KR_TOP_NUMBER`(85~110) |
| `bottomSystem` | `KR_BOTTOM_LETTER`(M·L·XL) 또는 `KR_BOTTOM_INCH`(28~36) |
| `usualFit` | 주로 입는 핏. `SLIM`, `REGULAR`, `SEMI_OVER`, `OVER`. null이면 레귤러로 계산 |

### PUT /api/sizes/profile

로그인 필요. 평소 사이즈를 통째로 바꿉니다. 모든 항목을 비울 수 있고, 표기와 라벨은 함께 보냅니다. 라벨은 `GET /api/sizes/profile/options`에 있는 값만 받습니다. 본문과 응답은 위 GET과 같은 모양입니다.

### GET /api/sizes/profile/options

로그인 불필요. 표기별로 고를 수 있는 라벨입니다.

응답 200:

```json
{
  "KR_TOP_LETTER": ["M", "L", "XL"],
  "KR_TOP_NUMBER": ["85", "90", "95", "100", "105", "110"],
  "KR_BOTTOM_LETTER": ["M", "L", "XL"],
  "KR_BOTTOM_INCH": ["28", "29", "30", "31", "32", "33", "34", "35", "36"]
}
```

### GET /api/sizes/garments?category=

로그인 필요. 내 기준 옷(확정된 주문에서 저장한 구매한 옷) 중 `category`(`TOP`, `OUTER`, `BOTTOM`)에 속한 것을 최근 구매 순으로 줍니다. 모두 취소된 옷은 나오지 않습니다.

응답 200 (일부):

```json
[
  {
    "id": 7,
    "brandName": "그레이 스튜디오",
    "productName": "데일리 세미오버 니트 00039",
    "sizeLabel": "L",
    "subType": "KNIT",
    "fit": "SEMI_OVER",
    "purchasedAt": "2026-05-21T01:02:00Z",
    "remainingQuantity": 1,
    "included": true,
    "fitFeedback": null
  }
]
```

| 항목 | 설명 |
|---|---|
| `remainingQuantity` | 부분 취소 뒤 남은 수량 |
| `included` | 추천 계산에 넣는지. false면 계산에서 뺀다 |
| `fitFeedback` | 핏 표시. `LOOSE`(큼), `GOOD`(잘 맞음), `TIGHT`(작음), 표시가 없으면 null. 가중치에만 쓴다(잘 맞음 ×1.5, 큼·작음 ×0.3) |

### PATCH /api/sizes/garments/{garmentId}

로그인 필요. 기준 옷을 추천 계산에 넣거나 뺍니다. 본문 `{ "included": false }`. 응답은 바뀐 기준 옷 하나(위 목록의 원소와 같은 모양)입니다. 남의 옷이면 404 `GARMENT_NOT_FOUND`입니다.

### PUT /api/sizes/garments/{garmentId}/fit-feedback

로그인 필요. 기준 옷에 핏 표시를 붙이거나 지웁니다. 본문 `{ "fitFeedback": "GOOD" }`(`LOOSE`/`GOOD`/`TIGHT`), 지우려면 `{ "fitFeedback": null }`. `included`와 따로 움직입니다. 응답은 바뀐 기준 옷 하나(위 목록의 원소와 같은 모양)입니다. 남의 옷이거나 없는 옷이면 404 `GARMENT_NOT_FOUND`, 없는 값이면 400 `INVALID_INPUT`입니다.

### PUT /api/sizes/preferences/{category}

로그인 필요. 추천이 두 사이즈 사이(근소)일 때 어느 쪽을 보여 줄지 카테고리별로 저장합니다. 본문 `{ "preference": "SNUG" }`(딱 맞게 = 작은 쪽) 또는 `"ROOMY"`(넉넉하게 = 큰 쪽). 응답 204.

### GET /api/sizes/recommendations?productId=

로그인하지 않아도 부를 수 있고, 그때는 `{"status":"LOGIN_REQUIRED", ...}`만 줍니다(나머지는 null 또는 빈 목록). 보고 있는 상품과 카테고리가 같은 기준 옷(`included`가 true인 것)과 평소 사이즈로 계산합니다. 아우터 상품은 여기에 산 상의와 상의 평소 사이즈를 더합니다(가슴만 비교, 가중치를 낮춤).

응답 200 (평소 사이즈 상의 L만 있는 회원, 상품 1):

```json
{
  "status": "CLOSE",
  "category": "TOP",
  "sizes": ["M", "L"],
  "preference": null,
  "basis": { "garmentCount": 0, "usesUsualSize": true, "crossCategoryShare": 0.0, "crossCategoryWarning": false },
  "ladder": {
    "sizeLabels": ["S", "M", "L", "XL", "XXL"],
    "position": 1.43,
    "points": [{ "garmentId": null, "name": "평소 사이즈 L", "usualSize": true, "sourceCategory": "TOP", "position": 1.43 }]
  },
  "summary": { "smallerCount": 0, "largerCount": 0, "closestGarmentName": null },
  "differences": [],
  "missingItems": ["TOTAL_LENGTH", "SHOULDER", "SLEEVE"],
  "noDataReason": null
}
```

| 항목 | 설명 |
|---|---|
| `status` | `RECOMMENDED`(한 사이즈), `CLOSE`(두 사이즈 사이, `sizes`에 작은 쪽·큰 쪽), `TOO_SMALL`(상품의 가장 큰 사이즈도 작음), `TOO_LARGE`(상품의 가장 작은 사이즈도 큼), `SINGLE_SIZE`(사이즈가 하나인 상품, `differences`로 cm 차이만), `NO_DATA`(추천하지 않음, 이유는 `noDataReason`), `LOGIN_REQUIRED` |
| `sizes` | 추천 사이즈. `TOO_SMALL`은 가장 큰 사이즈, `TOO_LARGE`는 가장 작은 사이즈 하나 |
| `preference` | `CLOSE`일 때 저장된 선호(`SNUG`/`ROOMY`). 없으면 null |
| `basis` | 계산에 쓴 기준 옷 수(평소 사이즈는 세지 않음, 아우터에서는 상의 포함)와 평소 사이즈를 썼는지. `crossCategoryShare`는 계산에 쓰인 가중치 중 다른 카테고리(아우터를 볼 때의 상의) 후보의 비중(소수 둘째 자리, 상의·바지는 0), `crossCategoryWarning`은 아우터에서 그 비중이 0.5 이상이라 주의 문구를 보일지 |
| `ladder.position` | 상품 사이즈 사다리 위의 전체 위치. 0이 가장 작은 사이즈, 1이 그다음 사이즈. 소수 둘째 자리까지 |
| `ladder.points` | 옷 한 벌(평소 사이즈 포함)마다의 위치. 평소 사이즈는 `garmentId`가 null이고 `usualSize`가 true. `sourceCategory`는 그 옷의 카테고리(평소 사이즈는 변환한 카테고리) |
| `summary` | 보여 주는 추천 사이즈보다 작은 쪽·큰 쪽에 있는 기준 옷 수와 가장 가까운 기준 옷. 평소 사이즈는 세지 않음. 사다리가 없는 상태에서는 null |
| `differences` | `SINGLE_SIZE`일 때만. 상품 실측 − 기록의 가중 평균(cm, 0.5 단위). 양수면 상품이 더 큼. 상의·아우터는 가슴·총장, 바지는 허리·허벅지 |
| `missingItems` | 상품 사이즈표에는 있지만 계산에 쓴 기록 **어느 것과도** 비교하지 못한 부위. 한 벌이라도 비교한 부위는 나오지 않음 |
| `noDataReason` | `NO_PROFILE`(쓸 기록과 평소 사이즈가 없음. 아우터는 아우터·상의 기록과 상의 평소 사이즈가 모두 없음. 기준 옷을 모두 뺀 경우도 포함), `NO_COMPARABLE_ITEMS`(기록은 있지만 비교할 수 있는 부위가 없음) |

## 후기 (review 서비스)

확정된 주문의 줄마다 후기를 하나 쓸 수 있습니다. 상품 후기 목록 외에는 로그인 필요입니다. size 서비스의 오류 형식과 같고, review 서비스의 code는 아래와 같습니다.

| 상태 코드 | code | 경우 |
|---|---|---|
| 400 | `INVALID_INPUT` | 별점이 1~5가 아님, 글이 10자 미만·1000자 초과, 없는 핏 값, 사진 형식(jpg·png·webp)·크기(5MB)·개수(3장) 위반 |
| 400 | `PHOTO_NOT_OWNED` | 파일 키가 내 것이 아니거나 이미 다른 후기에 붙어 있음 |
| 400 | `PHOTO_NOT_UPLOADED` | 파일 키가 R2에 없거나 올라간 파일이 규칙 밖 |
| 401 | `LOGIN_REQUIRED` | 로그인이 필요하거나 만료됨 |
| 404 | `ORDER_LINE_NOT_FOUND` | 후기 자격이 없거나 남의 주문 줄 |
| 404 | `REVIEW_NOT_FOUND` | 없는 후기이거나 남의 후기 |
| 409 | `REVIEW_LINE_CANCELLED` | 그 줄이 전부 취소됨 |
| 409 | `REVIEW_ALREADY_EXISTS` | 그 줄에 이미 후기가 있음 |
| 409 | `REVIEW_HIDDEN` | 전부 취소되어 숨긴 후기를 고치려 함(지우기는 됨) |
| 503 | `PHOTO_STORAGE_UNAVAILABLE` | R2 설정이 비었거나 응답하지 않음. 사진 없는 후기는 그대로 쓸 수 있음 |
| 503 | `DEPENDENCY_UNAVAILABLE` | member가 응답하지 않아 작성자 이름을 받지 못함. 저장하지 않음 |

### 후기 항목

```json
{
  "id": 1, "orderId": 7, "orderLineId": 10, "productId": 5,
  "brandName": "브랜드A", "productName": "반팔티", "sizeLabel": "L",
  "rating": 5, "content": "생각보다 두껍고 좋아요", "fit": "GOOD",
  "photos": [{ "objectKey": "reviews/3/2b9d….jpg", "url": "https://photos.example.com/reviews/3/2b9d….jpg" }],
  "authorName": "김*수", "createdAt": "2026-12-11T10:00:00.123456Z", "edited": false, "hidden": false
}
```

| 항목 | 설명 |
|---|---|
| `fit` | `LOOSE`(큼), `GOOD`(잘 맞음), `TIGHT`(작음). 고르지 않았으면 null |
| `authorName` | 작성할 때의 이름을 가린 것. 두 글자는 김*, 세 글자 이상은 처음과 끝만 남김 |
| `edited` | 쓴 뒤에 고쳤는지 |
| `hidden` | 그 줄이 전부 취소되어 상품 목록에서 빠졌는지. 내 후기에서만 true가 나옴 |

후기 페이지는 `{"items": [...], "totalCount": 12, "totalPages": 2, "page": 1}`이고 최신순, 10개씩입니다.

### POST /api/reviews/photo-uploads

로그인 필요. 사진 한 장을 R2에 바로 올릴 주소를 받습니다. 본문 `{"contentType": "image/jpeg", "size": 1048576}`. 응답 201 `{"objectKey": "reviews/3/….jpg", "uploadUrl": "https://…", "expiresAt": "…"}`. 화면은 `uploadUrl`로 `PUT`하고 `Content-Type`을 같은 값으로 보냅니다. 주소는 10분 동안 유효하고, 서명에 형식과 크기가 들어 있어 다른 파일은 올라가지 않습니다. 후기에 붙지 않은 사진은 하루 뒤 지워집니다.

### POST /api/reviews

로그인 필요. 본문 `{"orderLineId": 10, "rating": 5, "content": "…", "fit": "GOOD", "photoKeys": ["reviews/3/….jpg"]}`. `fit`, `photoKeys`는 생략할 수 있습니다. 응답 201 후기 항목. 핏을 고르면 size의 핏 표시에도 반영됩니다(마이페이지에서 더 늦게 표시한 값이 남음).

### PUT /api/reviews/{id}

로그인 필요. 별점, 글, 핏, 사진 목록 전체를 바꿉니다. 목록에서 빠진 사진은 떨어지고 하루 뒤 지워집니다. 응답 200 후기 항목.

### DELETE /api/reviews/{id}

로그인 필요. 응답 204. 지운 뒤 같은 줄에 다시 쓸 수 있습니다. 마이페이지 핏 표시는 그대로 둡니다.

### GET /api/reviews/{id}

로그인 필요. 내 후기 하나(숨긴 후기 포함). 응답 200 후기 항목.

### GET /api/reviews/me?page=

로그인 필요. 내 후기 페이지. 숨긴 후기도 나옵니다.

### GET /api/reviews/orders/{orderId}

로그인 필요. 그 주문에서 후기 자격이 있는 내 줄마다 상태입니다. 주문 확정 이벤트가 아직 처리되지 않은 줄은 빠집니다.

```json
[{ "orderLineId": 10, "status": "WRITABLE", "reviewId": null },
 { "orderLineId": 11, "status": "WRITTEN", "reviewId": 3 }]
```

`status`는 `WRITABLE`(쓸 수 있음), `WRITTEN`(씀), `CANCELLED`(전부 취소).

### GET /api/reviews?productId=&page=

로그인 불필요. 그 상품의 숨기지 않은 후기 페이지.

### GET /api/reviews/summary?productId=

로그인 불필요. 상품 후기 목록 위의 요약입니다. 숨긴 후기는 빠집니다. `productId`가 없거나 숫자가 아니면 400 `INVALID_INPUT`입니다.

응답 200:

```json
{ "count": 27, "averageRating": 4.3, "fit": { "total": 20, "loose": 4, "good": 14, "tight": 2 } }
```

| 항목 | 설명 |
|---|---|
| `count` | 후기 수 |
| `averageRating` | 별점 평균. 소수 첫째 자리 반올림. 후기가 없으면 null |
| `fit.total` | 핏을 고른 후기 수. `loose`(큼), `good`(잘 맞음), `tight`(작음)의 합 |

후기를 쓰거나, 별점을 바꾸거나, 지우거나, 취소로 숨기면 `review-events`에 `REVIEW_STATS_CHANGED`를 보낸다(키는 상품 번호). 값은 그 상품의 지금 후기 수, 별점 합, 버전이다. product는 버전이 클 때만 사본을 덮어쓴다.

## 베스트와 이건 어때요? (ranking 서비스)

판매량과 후기 통계는 5분마다 product와 review에서 받는다. 동기화가 한 번도 성공하지 못했으면 아래 두 조회 API는 503 `RANKING_NOT_READY`, 카드를 product에서 받지 못하면 503 `PRODUCT_UNAVAILABLE`이다. 카드(`product`)는 `GET /api/products`의 항목과 같은 모양이다.

### GET /api/rankings?category=&subType=&page=

로그인 불필요. 최근 30일 판매량 내림차순, 같으면 번호 오름차순. 한 페이지 20개, 최대 5페이지.

| 파라미터 | 설명 |
|---|---|
| category | `TOP`, `OUTER`, `BOTTOM`. 없으면 전체 |
| subType | 세부 유형 코드. category에 속하지 않으면 400 |
| page | 1~5. 기본값 1. 범위 밖이면 400 `INVALID_INPUT` |

```json
{
  "items": [
    { "rank": 1, "product": { "id": 75, "brandName": "노던 웍스", "name": "옥스포드 셔츠", "mainImage": "/images/products/75/main.svg",
                              "listPrice": 39900, "discountRate": 15, "salePrice": 33915, "soldOut": false },
      "averageRating": 4.3, "reviewCount": 27 }
  ],
  "page": 1,
  "totalPages": 5
}
```

- `averageRating`은 보정 전 평균이고 후기가 없으면 null.
- 동기화 사이에 판매가 멈춘 상품은 빠지고 순위 번호는 다시 매기지 않는다.

### GET /api/rankings/picks

로그인 선택. 토큰이 있고 최근 30일 조회·구매·찜 기록이 있으면 개인화(`personalized: true`), 아니면 상의·아우터·하의의 대체 구역.

관심 점수 = 최근 30일 조회(상품마다 하루 한 번) 1점 + 구매 줄 3점 + 지금 찜해 둔 상품(찜한 지 30일 안) 2점.

```json
{
  "personalized": true,
  "sections": [
    {
      "subType": "HOODIE", "subTypeName": "후드", "category": "TOP", "reason": "VIEWED",
      "items": [ { "product": { "id": 120, "...": "카드" }, "averageRating": null, "reviewCount": 0, "isNew": true } ]
    }
  ]
}
```

- `reason`: `VIEWED`(자주 봄), `POPULAR_CATEGORY`(대체 구역).
- `isNew`: 출시 30일 이내이고 후기가 없는 상품. 구역 앞쪽에 최대 2개.
- 상품이 하나도 없는 구역은 빠진다.

### POST /api/rankings/views

로그인 필요. 상품 상세를 열 때 보낸다.

```json
{ "productId": 75 }
```

204. 같은 날 두 번째부터와 판매 중이 아닌 상품은 204로 무시한다. `productId`가 없으면 400 `INVALID_INPUT`.

## 이미지

`/images/` 아래의 파일은 nginx가 직접 제공합니다. 상품 이미지 경로는 `/images/products/{상품 번호}/main.svg` 형태입니다.
