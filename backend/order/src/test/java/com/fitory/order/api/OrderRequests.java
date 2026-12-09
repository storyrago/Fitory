package com.fitory.order.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.order.support.TestClient.Res;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 주문 API 요청 본문을 만든다. */
final class OrderRequests {

    private OrderRequests() {}

    static Map<String, Object> item(Object variantId, Object quantity) {
        Map<String, Object> body = new HashMap<>();
        body.put("variantId", variantId);
        body.put("quantity", quantity);
        return body;
    }

    static Map<String, Object> preview(List<Map<String, Object>> items) {
        return Map.of("items", items);
    }

    static Map<String, Object> place(UUID requestId, List<Map<String, Object>> items, long addressId,
                                     int expectedTotalAmount, boolean fromCart) {
        return Map.of("requestId", requestId.toString(), "items", items, "addressId", addressId,
                "expectedTotalAmount", expectedTotalAmount, "fromCart", fromCart);
    }

    static void assertError(Res r, int status, String code) {
        assertThat(r.status()).isEqualTo(status);
        assertThat(r.body().get("code").asString()).isEqualTo(code);
    }
}
