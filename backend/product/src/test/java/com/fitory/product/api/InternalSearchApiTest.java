package com.fitory.product.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.fitory.product.search.IndexRebuilder;
import com.fitory.product.support.OpenSearchIntegrationTest;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class InternalSearchApiTest extends OpenSearchIntegrationTest {

    @Autowired
    IndexRebuilder rebuilder;

    @Test
    void 재색인을_시작하면_202이고_도는_중이면_409다() {
        product(brand("노던"), "TOP", "SHIRT", "셔츠", 50000, 0, "ON_SALE", "2026-01-01T00:00:00Z");

        // 잠금을 잡고 있으면 시작한 재색인이 기다리므로, 두 번째 요청은 늘 도는 중에 닿는다
        boolean ran = rebuilder.runExclusively(() -> {
            assertThat(reindex().statusCode()).isEqualTo(202);

            HttpResponse<String> second = reindex();
            assertThat(second.statusCode()).isEqualTo(409);
            JsonNode body = new JsonMapper().readTree(second.body());
            assertThat(body.get("code").asString()).isEqualTo("REINDEX_RUNNING");
            assertThat(body.get("message").asString()).isEqualTo("이미 재색인하고 있습니다.");
        });

        assertThat(ran).isTrue();
        await().atMost(Duration.ofSeconds(10)).until(() -> rebuilder.runExclusively(() -> { }));
        assertThat(openSearch.count("products")).isEqualTo(1);
    }

    private HttpResponse<String> reindex() {
        HttpRequest request = HttpRequest.newBuilder(
                        URI.create("http://localhost:" + port() + "/internal/search/reindex"))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
        try (HttpClient http = HttpClient.newHttpClient()) {
            return http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException | InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
