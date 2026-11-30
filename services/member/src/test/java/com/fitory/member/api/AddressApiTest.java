package com.fitory.member.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.member.support.IntegrationTest;
import com.fitory.member.support.TestClient;
import com.fitory.member.support.TestClient.Res;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class AddressApiTest extends IntegrationTest {

    private static final String BASE = "/api/members/me/addresses";

    @BeforeEach
    void setUp() {
        signUp("a@fitory.com", "Test1234!");
        login("a@fitory.com", "Test1234!");
    }

    private Map<String, Object> address(String label) {
        return Map.of("label", label, "recipient", "홍길동", "phone", "01012345678",
                "zipcode", "04524", "address1", "서울시 중구 세종대로 110", "address2", "101호");
    }

    private long add(String label) {
        return client.post(BASE, address(label)).body().get("id").asLong();
    }

    private JsonNode find(long id) {
        for (JsonNode n : client.get(BASE).body()) {
            if (n.get("id").asLong() == id) {
                return n;
            }
        }
        throw new AssertionError("배송지 없음: " + id);
    }

    @Test
    void 로그인하지_않으면_401이다() {
        assertThat(newClient().get(BASE).status()).isEqualTo(401);
    }

    @Test
    void 첫_배송지는_자동으로_기본_배송지가_된다() {
        Res first = client.post(BASE, address("집"));
        assertThat(first.status()).isEqualTo(201);
        assertThat(first.body().get("defaultAddress").asBoolean()).isTrue();
        assertThat(client.post(BASE, address("회사")).body().get("defaultAddress").asBoolean()).isFalse();
    }

    @Test
    void 다른_배송지를_기본으로_지정하면_기존_기본_지정이_해제된다() {
        long home = add("집");
        long office = add("회사");
        assertThat(client.put(BASE + "/" + office + "/default", null).status()).isEqualTo(204);
        assertThat(find(office).get("defaultAddress").asBoolean()).isTrue();
        assertThat(find(home).get("defaultAddress").asBoolean()).isFalse();
        assertThat(client.get(BASE).body().get(0).get("id").asLong()).isEqualTo(office);
    }

    @Test
    void 기본_배송지를_삭제하면_가장_최근_배송지가_기본이_된다() {
        long home = add("집");
        add("회사");
        long parents = add("본가");
        assertThat(client.delete(BASE + "/" + home, null).status()).isEqualTo(204);
        assertThat(client.get(BASE).body().size()).isEqualTo(2);
        assertThat(find(parents).get("defaultAddress").asBoolean()).isTrue();
    }

    @Test
    void 배송지를_수정할_수_있다() {
        long home = add("집");
        Res r = client.put(BASE + "/" + home, address("우리집"));
        assertThat(r.status()).isEqualTo(200);
        assertThat(find(home).get("label").asString()).isEqualTo("우리집");
        assertThat(find(home).get("defaultAddress").asBoolean()).isTrue();
    }

    @Test
    void 입력값이_틀리면_400이다() {
        Res r = client.post(BASE, Map.of("label", "", "recipient", "홍길동", "phone", "abc",
                "zipcode", "04524", "address1", "서울시"));
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.body().get("fieldErrors").size()).isEqualTo(2);
    }

    @Test
    void 남의_배송지에는_404로_응답한다() {
        long mine = add("집");
        TestClient other = newClient();
        other.post("/api/members", Map.of("email", "b@fitory.com", "password", "Test1234!",
                "name", "김철수", "phone", "01099998888", "termsAgreed", true));
        other.post("/api/auth/login", Map.of("email", "b@fitory.com", "password", "Test1234!"));

        assertThat(other.put(BASE + "/" + mine, address("탈취")).status()).isEqualTo(404);
        assertThat(other.put(BASE + "/" + mine + "/default", null).status()).isEqualTo(404);
        assertThat(other.delete(BASE + "/" + mine, null).status()).isEqualTo(404);
        assertThat(other.get(BASE).body().size()).isZero();
        assertThat(find(mine).get("label").asString()).isEqualTo("집");
    }
}
