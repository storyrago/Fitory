CREATE TABLE members (
    id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email           varchar(255) UNIQUE,
    password_hash   varchar(100),
    name            varchar(50),
    phone           varchar(11),
    status          varchar(20) NOT NULL CHECK (status IN ('ACTIVE', 'WITHDRAWN')),
    terms_agreed_at timestamptz NOT NULL,
    created_at      timestamptz NOT NULL,
    withdrawn_at    timestamptz,
    CONSTRAINT members_active_has_personal_info CHECK (
        status <> 'ACTIVE'
        OR (email IS NOT NULL AND password_hash IS NOT NULL AND name IS NOT NULL AND phone IS NOT NULL)
    ),
    CONSTRAINT members_phone_length CHECK (phone IS NULL OR char_length(phone) BETWEEN 10 AND 11)
);

CREATE TABLE addresses (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    member_id  bigint NOT NULL REFERENCES members (id),
    label      varchar(50) NOT NULL,
    recipient  varchar(50) NOT NULL,
    phone      varchar(11) NOT NULL,
    zipcode    varchar(10) NOT NULL,
    address1   varchar(200) NOT NULL,
    address2   varchar(200),
    is_default boolean NOT NULL,
    created_at timestamptz NOT NULL
);

-- 기본 배송지는 회원당 하나만 있을 수 있다
CREATE UNIQUE INDEX addresses_one_default_per_member ON addresses (member_id) WHERE is_default;
CREATE INDEX addresses_member_id_idx ON addresses (member_id);
