package com.fitory.review.domain;

/** 주문 줄 하나의 후기 상태. 주문 상세의 버튼을 정한다. */
public enum ReviewLineStatus {
    /** 후기를 쓸 수 있다. */
    WRITABLE,
    /** 후기를 썼다. 고치거나 지울 수 있다. */
    WRITTEN,
    /** 남은 수량이 0이다. 쓸 수 없고, 쓴 후기는 숨겨졌다. */
    CANCELLED
}
