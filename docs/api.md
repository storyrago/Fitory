# API 문서

1-A 단계에서 제공하는 API입니다. 모든 주소는 nginx(`http://localhost:8080`)를 거칩니다. 응답 예시는 시드 데이터로 띄운 서버에서 실제로 받은 값입니다(회원가입 응답의 번호만 예시입니다).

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

| 메서드와 주소 | 기능 | 로그인 |
|---|---|---|
| POST `/api/members` | 회원가입 | |
| GET `/api/members/email-availability?email=` | 이메일 중복 확인 | |
| POST `/api/auth/login` | 로그인 | |
| POST `/api/auth/logout` | 로그아웃 | 필요 |
| GET `/api/members/me` | 내 정보 조회 | 필요 |
| PATCH `/api/members/me` | 내 정보 수정 | 필요 |
| DELETE `/api/members/me` | 탈퇴 | 필요 |
| GET `/api/members/me/addresses` | 배송지 목록 | 필요 |
| POST `/api/members/me/addresses` | 배송지 추가 | 필요 |
| PUT `/api/members/me/addresses/{id}` | 배송지 수정 | 필요 |
| DELETE `/api/members/me/addresses/{id}` | 배송지 삭제 | 필요 |
| PUT `/api/members/me/addresses/{id}/default` | 기본 배송지로 지정 | 필요 |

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

| 메서드와 주소 | 기능 |
|---|---|
| GET `/api/categories` | 카테고리와 세부 유형 목록 |
| GET `/api/products` | 상품 목록 |
| GET `/api/products/{id}` | 상품 상세 |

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
| category | `TOP`, `OUTER`, `BOTTOM` | 필수 |
| subType | 세부 유형 코드 | 선택. category에 속하지 않는 값이면 400 |
| sort | `latest`, `price_asc`, `price_desc`, `discount_desc` | 기본값 `latest`. 가격순은 판매가 기준 |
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
      "brandName": "코튼 웍스",
      "name": "빈티지 레귤러 긴팔티 00075",
      "mainImage": "/images/products/75/main.svg",
      "listPrice": 35000,
      "discountRate": 68,
      "salePrice": 11200,
      "soldOut": true
    }
  ],
  "totalCount": 244,
  "totalPages": 13,
  "page": 1
}
```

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
  ]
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

## 이미지

`/images/` 아래의 파일은 nginx가 직접 제공합니다. 상품 이미지 경로는 `/images/products/{상품 번호}/main.svg` 형태입니다.
