package com.fitory.order.infra.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.order.application.ApiException;
import com.fitory.order.application.ErrorCode;
import com.fitory.order.domain.ShippingAddress;
import com.fitory.order.support.FakeHttpServer;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class HttpAddressBookTest {

    // member의 /internal/ 응답(AddressResponse) 그대로. 주문에 쓰지 않는 필드도 들어 있다
    private static final String ADDRESS = """
            {"id": 7, "label": "집", "recipient": "홍길동", "phone": "01012345678", "zipcode": "04524",
             "address1": "서울시 중구 세종대로 110", "address2": "101호", "defaultAddress": true}""";

    private final FakeHttpServer member = new FakeHttpServer();

    @AfterEach
    void tearDown() {
        member.close();
    }

    private HttpAddressBook bookAt(String baseUrl) {
        return new HttpAddressBook(FakeHttpServer.internalClient(baseUrl));
    }

    private static void assertUnavailable(Runnable call) {
        assertThatThrownBy(call::run)
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.code()).isEqualTo(ErrorCode.DEPENDENCY_UNAVAILABLE));
    }

    @Test
    void 회원과_배송지_번호로_묻고_주문에_복사할_값을_돌려준다() {
        member.respond(200, ADDRESS);

        assertThat(bookAt(member.baseUrl()).find(1, 7)).contains(
                new ShippingAddress("홍길동", "01012345678", "04524", "서울시 중구 세종대로 110", "101호"));
        assertThat(member.requests()).hasSize(1);
        assertThat(member.requests().getFirst().getPath()).isEqualTo("/internal/members/1/addresses/7");
    }

    @Test
    void member가_404면_빈_값이다() {
        member.respond(404, """
                {"code": "ADDRESS_NOT_FOUND", "message": "배송지를 찾을 수 없습니다.", "fieldErrors": []}""");

        assertThat(bookAt(member.baseUrl()).find(1, 99)).isEmpty();
    }

    @Test
    void member가_오류를_주거나_늦거나_없으면_DEPENDENCY_UNAVAILABLE이다() {
        member.respond(500, "{}");
        assertUnavailable(() -> bookAt(member.baseUrl()).find(1, 7));

        member.respond(200, ADDRESS).delay(Duration.ofSeconds(3));
        assertUnavailable(() -> bookAt(member.baseUrl()).find(1, 7));

        assertUnavailable(() -> bookAt(FakeHttpServer.closedBaseUrl()).find(1, 7));
    }
}
