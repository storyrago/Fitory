package com.fitory.review.infra.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.review.application.member.MemberNotFoundException;
import com.fitory.review.application.member.MemberUnavailableException;
import com.fitory.review.support.FakeHttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class HttpMemberClientTest {

    private final FakeHttpServer member = new FakeHttpServer();

    @AfterEach
    void tearDown() {
        member.close();
    }

    private HttpMemberClient clientAt(String baseUrl) {
        return new HttpMemberClient(FakeHttpServer.internalClient(baseUrl));
    }

    @Test
    void 회원_이름을_읽는다() {
        member.respond(200, "{\"id\": 3, \"name\": \"김철수\"}");

        assertThat(clientAt(member.baseUrl()).name(3)).isEqualTo("김철수");
        assertThat(member.requests().getFirst().getPath()).isEqualTo("/internal/members/3");
    }

    @Test
    void 없는_회원은_MemberNotFoundException이다() {
        member.respond(404, "{\"code\":\"NOT_FOUND\"}");

        assertThatThrownBy(() -> clientAt(member.baseUrl()).name(3)).isInstanceOf(MemberNotFoundException.class);
    }

    @Test
    void 응답이_없거나_이름이_비면_MemberUnavailableException이다() {
        assertThatThrownBy(() -> clientAt(FakeHttpServer.closedBaseUrl()).name(3))
                .isInstanceOf(MemberUnavailableException.class);

        member.respond(200, "{\"id\": 3, \"name\": \" \"}");
        assertThatThrownBy(() -> clientAt(member.baseUrl()).name(3))
                .isInstanceOf(MemberUnavailableException.class);
    }
}
