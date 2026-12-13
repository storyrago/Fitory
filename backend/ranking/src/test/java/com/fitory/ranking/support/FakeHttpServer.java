package com.fitory.ranking.support;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Spring 없이 다른 서비스(product, review, member)의 /internal/ 응답을 흉내 낸다. 받은 요청 주소를 기록한다. */
public class FakeHttpServer implements AutoCloseable {

    private final HttpServer server;
    private final List<URI> requests = new CopyOnWriteArrayList<>();
    private volatile int status = 200;
    private volatile String body = "";
    private volatile Duration delay = Duration.ZERO;

    public FakeHttpServer() {
        try {
            server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        server.setExecutor(Executors.newCachedThreadPool());
        server.createContext("/", exchange -> {
            requests.add(exchange.getRequestURI());
            try {
                Thread.sleep(delay);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            } catch (IOException ignored) {
                // 클라이언트가 시간 초과로 먼저 끊었다
            }
        });
        server.start();
    }

    public FakeHttpServer respond(int status, String body) {
        this.status = status;
        this.body = body;
        return this;
    }

    public FakeHttpServer delay(Duration delay) {
        this.delay = delay;
        return this;
    }

    public List<URI> requests() {
        return requests;
    }

    public String baseUrl() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    /** 서버가 없는 주소. 연결이 거절된다. */
    public static String closedBaseUrl() {
        FakeHttpServer s = new FakeHttpServer();
        String url = s.baseUrl();
        s.close();
        return url;
    }

    /** BeanConfig의 memberClient, productClient, reviewClient와 같은 시간 제한(연결 1초, 응답 2초). */
    public static RestClient internalClient(String baseUrl) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(2));
        return RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
