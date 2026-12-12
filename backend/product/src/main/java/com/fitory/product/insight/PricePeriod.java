package com.fitory.product.insight;

import java.time.Instant;

/** 가격 이력 한 줄. [from, to) 동안 이 가격이었다. to가 null이면 지금 가격이다. */
public record PricePeriod(Instant from, Instant to, int listPrice, int discountRate) {
}
