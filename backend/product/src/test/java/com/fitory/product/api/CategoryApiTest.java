package com.fitory.product.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.support.IntegrationTest;
import com.fitory.product.support.TestClient.Res;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class CategoryApiTest extends IntegrationTest {

    @Test
    void 카테고리_세_개와_세부_유형을_순서대로_돌려준다() {
        Res r = client.get("/api/categories");
        assertThat(r.status()).isEqualTo(200);
        JsonNode body = r.body();
        assertThat(body.size()).isEqualTo(3);
        assertThat(body.get(0).get("code").asString()).isEqualTo("TOP");
        assertThat(body.get(0).get("name").asString()).isEqualTo("상의");
        assertThat(body.get(0).get("subTypes").size()).isEqualTo(6);
        assertThat(body.get(0).get("subTypes").get(0).get("code").asString()).isEqualTo("SHORT_SLEEVE_TEE");
        assertThat(body.get(0).get("subTypes").get(0).get("name").asString()).isEqualTo("반팔티");
        assertThat(body.get(1).get("code").asString()).isEqualTo("OUTER");
        assertThat(body.get(1).get("subTypes").get(5).get("name").asString()).isEqualTo("베스트");
        assertThat(body.get(2).get("subTypes").size()).isEqualTo(5);
    }

    @Test
    void 응답에_요청_번호_헤더가_있다() {
        assertThat(client.get("/api/categories").requestId()).isPresent();
    }
}
