package com.fitory.order.api;

import java.util.List;

public record CartResponse(List<CartLineResponse> items) {
}
