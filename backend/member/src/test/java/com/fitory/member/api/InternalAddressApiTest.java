package com.fitory.member.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.member.support.IntegrationTest;
import com.fitory.member.support.TestClient.Res;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class InternalAddressApiTest extends IntegrationTest {

    /** 로그인한 회원으로 배송지를 등록하고 번호를 돌려준다. */
    private long addAddress(String email) {
        login(email, "Test1234!");
        long id = client.post("/api/members/me/addresses", Map.of(
                "label", "집", "recipient", "김철수", "phone", "01098765432",
                "zipcode", "04524", "address1", "서울시 중구 세종대로 110", "address2", "101호"))
                .body().get("id").asLong();
        client.cookie(null);
        return id;
    }

    private Res find(long memberId, long addressId) {
        return newClient().get("/internal/members/" + memberId + "/addresses/" + addressId);
    }

    @Test
    void 회원의_배송지를_돌려준다() {
        long a = signUp("a@fitory.com", "Test1234!");
        long address = addAddress("a@fitory.com");

        Res r = find(a, address);

        assertThat(r.status()).isEqualTo(200);
        JsonNode body = r.body();
        assertThat(body.get("id").asLong()).isEqualTo(address);
        assertThat(body.get("label").asString()).isEqualTo("집");
        assertThat(body.get("recipient").asString()).isEqualTo("김철수");
        assertThat(body.get("phone").asString()).isEqualTo("01098765432");
        assertThat(body.get("zipcode").asString()).isEqualTo("04524");
        assertThat(body.get("address1").asString()).isEqualTo("서울시 중구 세종대로 110");
        assertThat(body.get("address2").asString()).isEqualTo("101호");
        assertThat(body.get("defaultAddress").asBoolean()).isTrue();
    }

    @Test
    void 다른_회원의_배송지는_404다() {
        long a = signUp("a@fitory.com", "Test1234!");
        signUp("b@fitory.com", "Test1234!");
        long bAddress = addAddress("b@fitory.com");

        Res r = find(a, bAddress);

        assertThat(r.status()).isEqualTo(404);
        assertThat(r.body().get("code").asString()).isEqualTo("NOT_FOUND");
    }

    @Test
    void 탈퇴한_회원의_배송지는_404다() {
        long a = signUp("a@fitory.com", "Test1234!");
        long address = addAddress("a@fitory.com");
        jdbc.sql("""
                UPDATE members SET status = 'WITHDRAWN', email = NULL, password_hash = NULL, name = NULL, phone = NULL
                WHERE id = ?""").param(a).update();

        Res r = find(a, address);

        assertThat(r.status()).isEqualTo(404);
        assertThat(r.body().get("code").asString()).isEqualTo("NOT_FOUND");
    }

    @Test
    void 없는_회원은_404다() {
        Res r = find(999999, 1);

        assertThat(r.status()).isEqualTo(404);
        assertThat(r.body().get("code").asString()).isEqualTo("NOT_FOUND");
    }
}
