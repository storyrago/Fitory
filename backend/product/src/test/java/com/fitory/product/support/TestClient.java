package com.fitory.product.support;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Optional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 실제 HTTP로 서비스를 호출한다. cookie로 정한 access_token을 요청마다 붙인다. */
public class TestClient {

    public record Res(int status, JsonNode body, Optional<String> requestId) {}

    private final HttpClient http = HttpClient.newHttpClient();
    private final JsonMapper mapper = new JsonMapper();
    private final String base;
    private String cookie;

    public TestClient(int port) {
        this.base = "http://localhost:" + port;
    }

    /** "access_token=값" 형태. null이면 쿠키를 붙이지 않는다. */
    public void cookie(String raw) {
        this.cookie = raw;
    }

    public Res get(String path) {
        return send(request(path).GET().build());
    }

    public Res put(String path, String json) {
        return send(request(path)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build());
    }

    /** 본문 없는 PUT(찜하기). */
    public Res put(String path) {
        return send(request(path).PUT(HttpRequest.BodyPublishers.noBody()).build());
    }

    public Res delete(String path) {
        return send(request(path).DELETE().build());
    }

    private HttpRequest.Builder request(String path) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + path));
        if (cookie != null) {
            b.header("Cookie", cookie);
        }
        return b;
    }

    private Res send(HttpRequest request) {
        try {
            HttpResponse<String> r = http.send(request, HttpResponse.BodyHandlers.ofString());
            boolean json = r.headers().firstValue("content-type").orElse("").contains("json");
            JsonNode node = json && !r.body().isBlank() ? mapper.readTree(r.body()) : null;
            return new Res(r.statusCode(), node, r.headers().firstValue("X-Request-Id"));
        } catch (IOException | InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
