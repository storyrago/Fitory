package com.fitory.review.infra.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fitory.review.application.member.MemberNotFoundException;
import com.fitory.review.application.member.MemberUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** member의 GET /internal/members/{memberId}. 후기 작성자 이름을 받는다. */
@Component
public class HttpMemberClient implements MemberClient {

    private static final Logger log = LoggerFactory.getLogger(HttpMemberClient.class);

    private final RestClient memberClient;

    public HttpMemberClient(@Qualifier("memberClient") RestClient memberClient) {
        this.memberClient = memberClient;
    }

    @Override
    public String name(long memberId) {
        MemberBody b;
        try {
            b = memberClient.get().uri("/internal/members/{id}", memberId).retrieve().body(MemberBody.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new MemberNotFoundException(memberId);
        } catch (RestClientException e) {
            log.warn("member에 회원 이름을 묻지 못했습니다. 회원 {}: {}", memberId, e.getMessage());
            throw new MemberUnavailableException("member에 회원 이름을 묻지 못했습니다: " + memberId, e);
        }
        if (b == null || b.name() == null || b.name().isBlank()) {
            throw new MemberUnavailableException("member 응답에 이름이 없습니다: " + memberId, null);
        }
        return b.name();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record MemberBody(Long id, String name) {
    }
}
