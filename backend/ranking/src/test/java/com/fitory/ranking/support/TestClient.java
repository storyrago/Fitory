package com.fitory.ranking.support;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 실제 HTTP로 서비스를 호출한다. access_token 쿠키를 브라우저처럼 기억한다. */
public class TestClient {

    public record Res(int status, JsonNode body, String text, List<String> setCookies) {}

    private final HttpClient http = HttpClient.newHttpClient();
    private final JsonMapper mapper = new JsonMapper();
    private final String base;
    private String cookie;

    public TestClient(int port) {
        this.base = "http://localhost:" + port;
    }

    /** "access_token=값" 형태의 쿠키를 직접 지정한다. null이면 쿠키를 지운다. */
    public void cookie(String raw) {
        this.cookie = raw;
    }

    public Res get(String path) { return send("GET", path, null); }
    public Res post(String path, Object body) { return send("POST", path, body); }
    public Res put(String path, Object body) { return send("PUT", path, body); }
    public Res patch(String path, Object body) { return send("PATCH", path, body); }
    public Res delete(String path, Object body) { return send("DELETE", path, body); }

    public Res send(String method, String path, Object body) {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + path));
            if (cookie != null) {
                b.header("Cookie", cookie);
            }
            if (body == null) {
                b.method(method, HttpRequest.BodyPublishers.noBody());
            } else {
                b.header("Content-Type", "application/json");
                b.method(method, HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)));
            }
            HttpResponse<String> r = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
            List<String> setCookies = r.headers().allValues("set-cookie");
            for (String s : setCookies) {
                if (s.startsWith("access_token=")) {
                    String pair = s.substring(0, s.indexOf(';'));
                    cookie = pair.equals("access_token=") ? null : pair;
                }
            }
            boolean json = r.headers().firstValue("content-type").orElse("").contains("json");
            JsonNode node = json && !r.body().isBlank() ? mapper.readTree(r.body()) : null;
            return new Res(r.statusCode(), node, r.body(), setCookies);
        } catch (IOException | InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
