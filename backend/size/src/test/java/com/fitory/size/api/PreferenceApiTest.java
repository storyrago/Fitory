package com.fitory.size.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.size.support.IntegrationTest;
import com.fitory.size.support.TestClient;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PreferenceApiTest extends IntegrationTest {

    private TestClient member1;

    @BeforeEach
    void setUp() {
        member1 = clientFor(1);
    }

    private List<String> saved(long memberId) {
        return jdbc.sql("SELECT category || ':' || preference FROM fit_preferences WHERE member_id = ? ORDER BY category")
                .param(memberId).query(String.class).list();
    }

    @Test
    void P1_카테고리마다_저장하고_다시_고르면_바꾼다() {
        assertThat(member1.put("/api/sizes/preferences/TOP", Map.of("preference", "SNUG")).status()).isEqualTo(204);
        assertThat(member1.put("/api/sizes/preferences/BOTTOM", Map.of("preference", "ROOMY")).status())
                .isEqualTo(204);
        assertThat(member1.put("/api/sizes/preferences/TOP", Map.of("preference", "ROOMY")).status()).isEqualTo(204);

        assertThat(saved(1)).containsExactly("BOTTOM:ROOMY", "TOP:ROOMY");
        assertThat(saved(2)).isEmpty();
    }

    @Test
    void P2_모르는_값이면_400이다() {
        assertThat(member1.put("/api/sizes/preferences/TOP", Map.of("preference", "LOOSE")).body()
                .get("code").asString()).isEqualTo("INVALID_INPUT");
        assertThat(member1.put("/api/sizes/preferences/SHOES", Map.of("preference", "SNUG")).status())
                .isEqualTo(400);
        assertThat(member1.put("/api/sizes/preferences/TOP", Map.of()).status()).isEqualTo(400);
        assertThat(saved(1)).isEmpty();
    }

    @Test
    void P3_로그인하지_않으면_401이다() {
        assertThat(newClient().put("/api/sizes/preferences/TOP", Map.of("preference", "SNUG")).status())
                .isEqualTo(401);
    }
}
