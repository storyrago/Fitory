package com.fitory.order.application;

import java.util.List;

/** 판매하지 않는 옵션 번호. 화면이 해당 줄을 표시하는 데 쓴다. */
public record UnavailableDetail(List<Long> variantIds) {
}
