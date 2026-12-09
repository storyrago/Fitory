package com.fitory.order.api;

import static com.fitory.order.api.OrderRequests.assertError;
import static com.fitory.order.api.OrderRequests.item;
import static com.fitory.order.api.OrderRequests.preview;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.order.support.IntegrationTest;
import com.fitory.order.support.TestClient;
import com.fitory.order.support.TestClient.Res;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class OrderPreviewApiTest extends IntegrationTest {

    private static final String PREVIEW = "/api/orders/preview";

    private TestClient member1;

    @BeforeEach
    void setUp() {
        givenOrderFixtures();
        member1 = clientFor(1);
    }

    @Test
    void 현재_판매가로_품목_금액과_배송비와_결제_금액을_계산한다() {
        Res r = member1.post(PREVIEW, preview(List.of(item(101, 2), item(102, 1))));

        assertThat(r.status()).isEqualTo(200);
        JsonNode lines = r.body().get("lines");
        assertThat(lines.size()).isEqualTo(2);
        JsonNode first = lines.get(0);
        assertThat(first.get("variantId").asLong()).isEqualTo(101);
        assertThat(first.get("productId").asLong()).isEqualTo(1010);
        assertThat(first.get("brandName").asString()).isEqualTo("브랜드101");
        assertThat(first.get("productName").asString()).isEqualTo("상품101");
        assertThat(first.get("sizeLabel").asString()).isEqualTo("M");
        assertThat(first.get("mainImage").asString()).isEqualTo("/images/products/1010/main.svg");
        assertThat(first.get("unitPrice").asInt()).isEqualTo(20000);
        assertThat(first.get("quantity").asInt()).isEqualTo(2);
        assertThat(first.get("lineAmount").asInt()).isEqualTo(40000);
        assertThat(first.get("stockStatus").asString()).isEqualTo("AVAILABLE");
        assertThat(lines.get(1).get("variantId").asLong()).isEqualTo(102);
        assertThat(lines.get(1).get("unitPrice").asInt()).isEqualTo(9000);
        assertThat(lines.get(1).get("lineAmount").asInt()).isEqualTo(9000);
        assertThat(r.body().get("itemsAmount").asInt()).isEqualTo(49000);
        assertThat(r.body().get("shippingFee").asInt()).isEqualTo(3000);
        assertThat(r.body().get("totalAmount").asInt()).isEqualTo(52000);
    }

    @Test
    void 품목_금액이_5만원_이상이면_배송비가_없다() {
        Res r = member1.post(PREVIEW, preview(List.of(item(101, 2), item(102, 2))));

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("itemsAmount").asInt()).isEqualTo(58000);
        assertThat(r.body().get("shippingFee").asInt()).isZero();
        assertThat(r.body().get("totalAmount").asInt()).isEqualTo(58000);
    }

    @Test
    void 품절_옵션은_계산하고_재고_상태를_알려_준다() {
        Res r = member1.post(PREVIEW, preview(List.of(item(103, 1))));

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("lines").get(0).get("stockStatus").asString()).isEqualTo("SOLD_OUT");
        assertThat(r.body().get("totalAmount").asInt()).isEqualTo(18000);
    }

    @Test
    void 판매_중지이거나_없는_옵션이면_409이고_그_번호를_알려_준다() {
        Res stopped = member1.post(PREVIEW, preview(List.of(item(101, 1), item(104, 1))));
        assertError(stopped, 409, "PRODUCT_NOT_AVAILABLE");
        assertThat(stopped.body().get("detail").get("variantIds").size()).isEqualTo(1);
        assertThat(stopped.body().get("detail").get("variantIds").get(0).asLong()).isEqualTo(104);

        Res missing = member1.post(PREVIEW, preview(List.of(item(999, 1))));
        assertError(missing, 409, "PRODUCT_NOT_AVAILABLE");
        assertThat(missing.body().get("detail").get("variantIds").get(0).asLong()).isEqualTo(999);
    }

    @Test
    void 품목이_1에서_50개가_아니거나_수량이_틀리거나_같은_옵션이_두_번이면_400이다() {
        List<Map<String, Object>> many = new ArrayList<>();
        for (long v = 1; v <= 51; v++) {
            many.add(item(v, 1));
        }

        assertError(member1.post(PREVIEW, preview(List.of())), 400, "INVALID_INPUT");
        assertError(member1.post(PREVIEW, preview(many)), 400, "INVALID_INPUT");
        assertError(member1.post(PREVIEW, preview(List.of(item(101, 0)))), 400, "INVALID_INPUT");
        assertError(member1.post(PREVIEW, preview(List.of(item(101, 11)))), 400, "INVALID_INPUT");
        assertError(member1.post(PREVIEW, preview(List.of(item(101, 1), item(101, 2)))), 400, "INVALID_INPUT");
    }

    @Test
    void product가_응답하지_않으면_503이다() {
        catalog.down(true);

        assertError(member1.post(PREVIEW, preview(List.of(item(101, 1)))), 503, "DEPENDENCY_UNAVAILABLE");
    }
}
