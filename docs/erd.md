# ERD

서비스마다 DB가 따로 있고 서로의 테이블을 참조하지 않습니다. 스키마는 각 서비스의 Flyway 변경 파일(`src/main/resources/db/migration`)이 만듭니다.

금액은 원 단위 정수, 길이는 cm 단위 소수 한 자리입니다.

## member_db

```mermaid
erDiagram
    members ||--o{ addresses : "배송지"

    members {
        bigint id PK
        varchar email UK "탈퇴 시 비움"
        varchar password_hash "BCrypt. 탈퇴 시 비움"
        varchar name "탈퇴 시 비움"
        varchar phone "숫자 10~11자리. 탈퇴 시 비움"
        varchar status "ACTIVE, WITHDRAWN"
        timestamptz terms_agreed_at
        timestamptz created_at
        timestamptz withdrawn_at
    }

    addresses {
        bigint id PK
        bigint member_id FK
        varchar label "배송지명"
        varchar recipient
        varchar phone
        varchar zipcode
        varchar address1
        varchar address2 "비울 수 있음"
        boolean is_default
        timestamptz created_at
    }
```

| 제약 | 내용 |
|---|---|
| members CHECK | status가 ACTIVE이면 email, password_hash, name, phone이 모두 있어야 한다 |
| members.email 유일 | 탈퇴하면 email을 비우므로 같은 이메일로 다시 가입할 수 있다 |
| addresses 조건부 유일 인덱스 | `is_default`가 true인 행은 `member_id`당 하나만 있을 수 있다 |

탈퇴해도 members의 행은 지우지 않습니다. 회원 번호가 남아 있어야 다음 단계의 주문 기록이 가리킬 대상이 유지됩니다.

## product_db

```mermaid
erDiagram
    brands ||--o{ products : "브랜드"
    sub_types ||--o{ products : "세부 유형과 카테고리의 짝"
    sub_types ||--o{ sub_type_measurement_items : "필수 실측 항목"
    products ||--o{ product_images : "이미지"
    products ||--o{ product_variants : "사이즈 옵션"
    product_variants ||--o{ variant_measurements : "실측값"
    product_variants ||--|| stocks : "재고"
    products ||--o{ product_materials : "혼용률"
    products ||--o{ product_seasons : "계절"
    products ||--o{ price_histories : "가격 이력"
    product_variants ||--o{ variant_daily_sales : "날짜별 판매량"

    brands {
        bigint id PK
        varchar name UK
        text description
        varchar logo_image
    }

    sub_types {
        varchar code PK "SHIRT, COAT, DENIM 등 17개"
        varchar category "TOP, OUTER, BOTTOM"
        varchar name "화면 표시 이름"
        int sort_order
    }

    sub_type_measurement_items {
        varchar sub_type PK, FK
        varchar item PK "TOTAL_LENGTH, CHEST 등"
        int sort_order "사이즈표의 열 순서"
    }

    products {
        bigint id PK
        bigint brand_id FK
        varchar category FK "sub_type과 함께 sub_types를 참조"
        varchar sub_type FK
        varchar fit "SLIM, REGULAR, SEMI_OVER, OVER"
        varchar name
        text description
        int list_price "정가. 0 초과"
        int discount_rate "0~99"
        int sale_price "생성 컬럼. DB가 계산"
        varchar status "ON_SALE, STOPPED"
        timestamptz created_at
        varchar thickness "THIN, MEDIUM, THICK. NULL 허용"
        varchar sheerness "NONE, SLIGHT, SHEER. NULL 허용"
        varchar stretch "NONE, SLIGHT, GOOD. NULL 허용"
        boolean has_lining "아우터만 값이 있음"
    }

    product_images {
        bigint id PK
        bigint product_id FK
        varchar type "MAIN, SUB, DETAIL"
        varchar path
        int sort_order
    }

    product_variants {
        bigint id PK
        bigint product_id FK
        varchar size_label "S, M, 95, 30, FREE 등"
        int sort_order
    }

    variant_measurements {
        bigint variant_id PK, FK
        varchar item PK "실측 항목 코드"
        numeric value_cm "0 초과"
    }

    stocks {
        bigint variant_id PK, FK
        int quantity "0 이상"
    }

    product_materials {
        bigint product_id PK, FK
        varchar fiber PK "COTTON, POLYESTER 등 10종"
        int percent "1~100. 합 100은 애플리케이션이 검사"
    }

    product_seasons {
        bigint product_id PK, FK
        varchar season PK "SPRING, SUMMER, FALL, WINTER"
    }

    price_histories {
        bigint product_id PK, FK
        tstzrange valid_period PK "WITHOUT OVERLAPS. 끝이 비면 지금 가격"
        int list_price
        int discount_rate
    }

    variant_daily_sales {
        bigint variant_id PK, FK
        date sale_date PK "서울 시간"
        int quantity "0 이상"
    }
```

| 제약 | 내용 |
|---|---|
| products 복합 외래 키 | `(sub_type, category)`가 `sub_types(code, category)`를 참조한다. 세부 유형과 카테고리의 짝이 맞지 않으면 DB가 거부한다 |
| products.sale_price 생성 컬럼 | `list_price * (100 - discount_rate) / 100`. 원 미만은 버린다. 직접 값을 넣을 수 없다 |
| products 인덱스 | `(category, status, created_at)`, `(category, status, sale_price)`, `(category, status, discount_rate)`. 목록의 정렬 기준마다 하나씩이다 |
| product_variants 유일 | `(product_id, size_label)` |
| CHECK | 정가 0 초과, 할인율 0~99, 재고 0 이상, 실측값 0 초과 |

### 설계에서 정한 것

- **실측값은 컬럼이 아니라 행으로 둔다.** 세부 유형마다 실측 항목이 다르다(셔츠는 소매길이가 있고 베스트는 없고, 바지는 허리단면과 밑위가 있다). 항목당 한 줄로 두면 항목 차이를 받아들이면서 값의 타입은 DB가 검증한다.
- **세부 유형별 필수 실측 항목은 코드 테이블에 둔다.** `sub_type_measurement_items`가 "이 세부 유형의 사이즈표에는 어떤 열이 어떤 순서로 나오는가"를 정한다.
- **category는 sub_type에서 알 수 있는 값이지만 products에 함께 둔다.** 목록 조회 인덱스의 첫 컬럼으로 쓰기 위해서다. 두 값이 어긋나지 않도록 복합 외래 키로 막는다.
- **품절은 저장하지 않는다.** `status`는 판매자가 팔기로 했는가이고, 품절은 재고에서 계산한다.
- **재고는 사이즈 옵션과 다른 테이블에 둔다.** 사이즈 이름과 실측값은 거의 바뀌지 않고 재고는 주문마다 바뀐다.
- `price_histories`는 `products`의 정가·할인율이 바뀔 때 트리거 `products_price_history`가 쓴다.
