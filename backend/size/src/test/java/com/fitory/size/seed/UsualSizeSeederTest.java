package com.fitory.size.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.size.support.IntegrationTest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.OptionalLong;
import org.junit.jupiter.api.Test;

class UsualSizeSeederTest extends IntegrationTest {

    private static final String EMAIL = "demo-usual@fitory.com";
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-08T00:00:00Z"), ZoneOffset.UTC);

    private UsualSizeSeeder seeder(MemberDirectory members) {
        return new UsualSizeSeeder(members, jdbc, CLOCK, EMAIL, Duration.ofMillis(10), Duration.ofSeconds(1));
    }

    private static MemberDirectory only(String email, long id) {
        return e -> e.equals(email) ? OptionalLong.of(id) : OptionalLong.empty();
    }

    private Map<String, Object> profile(long memberId) {
        return jdbc.sql("""
                SELECT top_system, top_label, bottom_system, bottom_label, usual_fit
                FROM member_size_profiles WHERE member_id = ?""")
                .param(memberId).query().singleRow();
    }

    private long profileCount() {
        return jdbc.sql("SELECT count(*) FROM member_size_profiles").query(Long.class).single();
    }

    @Test
    void D1_시연_회원을_찾으면_평소_사이즈만_넣는다() {
        assertThat(seeder(only(EMAIL, 203)).seedOnce()).isTrue();

        Map<String, Object> row = profile(203);
        assertThat(row.get("top_system")).isEqualTo("KR_TOP_LETTER");
        assertThat(row.get("top_label")).isEqualTo("L");
        assertThat(row.get("bottom_system")).isEqualTo("KR_BOTTOM_INCH");
        assertThat(row.get("bottom_label")).isEqualTo("32");
        assertThat(row.get("usual_fit")).isNull();
        assertThat(jdbc.sql("SELECT count(*) FROM reference_garments").query(Long.class).single()).isZero();
    }

    @Test
    void D2_다시_돌려도_한_행이고_사용자가_바꾼_값을_덮지_않는다() {
        UsualSizeSeeder seeder = seeder(only(EMAIL, 203));
        seeder.seedOnce();
        jdbc.sql("UPDATE member_size_profiles SET top_label = 'XL' WHERE member_id = 203").update();

        assertThat(seeder.seedOnce()).isTrue();

        assertThat(profileCount()).isEqualTo(1);
        assertThat(profile(203).get("top_label")).isEqualTo("XL");
    }

    @Test
    void D3_회원을_아직_찾지_못하면_아무것도_넣지_않고_false다() {
        assertThat(seeder(e -> OptionalLong.empty()).seedOnce()).isFalse();

        assertThat(profileCount()).isZero();
    }
}
