package com.fitory.size.seed;

import java.util.OptionalLong;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/** member의 GET /internal/members?email= (PR2, 계약 F). 없으면 404. */
@Component
@Profile("dev")
public class HttpMemberDirectory implements MemberDirectory {

    record MemberId(long id) {}

    private final RestClient memberClient;

    public HttpMemberDirectory(@Qualifier("memberClient") RestClient memberClient) {
        this.memberClient = memberClient;
    }

    @Override
    public OptionalLong memberIdByEmail(String email) {
        try {
            MemberId found = memberClient.get()
                    .uri(uri -> uri.path("/internal/members").queryParam("email", email).build())
                    .retrieve()
                    .body(MemberId.class);
            return found == null ? OptionalLong.empty() : OptionalLong.of(found.id());
        } catch (HttpClientErrorException.NotFound e) {
            return OptionalLong.empty();
        }
    }
}
