package com.fitory.product.support;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Optional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 실제 HTTP로 서비스를 호출한다. product의 API는 모두 공개 GET이다. */
public class TestClient {

    public record Res(int status, JsonNode body, Optional<String> requestId) {}

    private final HttpClient http = HttpClient.newHttpClient();
    private final JsonMapper mapper = new JsonMapper();
    private final String base;

    public TestClient(int port) {
        this.base = "http://localhost:" + port;
    }

    public Res get(String path) {
        try {
            HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(base + path)).build(),
                    HttpResponse.BodyHandlers.ofString());
            boolean json = r.headers().firstValue("content-type").orElse("").contains("json");
            JsonNode node = json && !r.body().isBlank() ? mapper.readTree(r.body()) : null;
            return new Res(r.statusCode(), node, r.headers().firstValue("X-Request-Id"));
        } catch (IOException | InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
