package com.fitory.member.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.member.support.IntegrationTest;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

class RequestIdFilterTest extends IntegrationTest {

    @Value("${local.server.port}")
    int port;

    private HttpResponse<String> call(String requestId) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + "/api/members/email-availability?email=a@fitory.com"));
        if (requestId != null) {
            b.header("X-Request-Id", requestId);
        }
        return HttpClient.newHttpClient().send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void 받은_요청_번호를_응답_헤더에_그대로_돌려준다() throws Exception {
        assertThat(call("req-123").headers().firstValue("X-Request-Id")).contains("req-123");
    }

    @Test
    void 요청_번호가_없으면_새로_만든다() throws Exception {
        assertThat(call(null).headers().firstValue("X-Request-Id")).isPresent();
    }
}
