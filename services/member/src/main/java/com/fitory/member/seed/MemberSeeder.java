package com.fitory.member.seed;

import com.fitory.member.domain.Member;
import com.fitory.member.domain.MemberRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Random;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 개발 환경에서 DB가 비어 있을 때 가상 회원을 만든다. 난수 기준값을 고정해 매번 같은 데이터가 나온다.
 * 4단계가 끝나면 DB 덤프로 대체하고 이 클래스를 삭제한다.
 */
@Component
@Profile("dev")
public class MemberSeeder implements ApplicationRunner {

    static final String TEST_EMAIL = "test@fitory.com";
    static final String TEST_PASSWORD = "Test1234!";

    private static final long RANDOM_SEED = 20261130L;
    private static final Instant BASE_TIME = Instant.parse("2026-01-01T00:00:00Z");
    private static final String[] SURNAMES = {"김", "이", "박", "최", "정", "강", "조", "윤", "장", "임"};
    private static final String[] GIVEN_NAMES = {"민준", "서연", "도윤", "지우", "하준", "서현", "예준", "수아", "지호", "하은"};

    private final MemberRepository members;
    private final PasswordEncoder encoder;
    private final int memberCount;

    public MemberSeeder(MemberRepository members, PasswordEncoder encoder,
                        @Value("${fitory.seed.member-count}") int memberCount) {
        this.members = members;
        this.encoder = encoder;
        this.memberCount = memberCount;
    }

    @Override
    public void run(ApplicationArguments args) {
        // 관리자 계정이 먼저 만들어질 수 있으므로 회원 수가 아니라 테스트 계정으로 판단한다
        if (members.existsByEmail(TEST_EMAIL)) {
            return;
        }
        // 가상 회원은 모두 같은 비밀번호 해시를 쓴다
        String hash = encoder.encode(TEST_PASSWORD);
        members.save(Member.join(TEST_EMAIL, hash, "테스트회원", "01012345678", BASE_TIME));

        Random random = new Random(RANDOM_SEED);
        for (int i = 1; i <= memberCount; i++) {
            String email = "user%04d@example.com".formatted(i);
            String name = SURNAMES[random.nextInt(SURNAMES.length)] + GIVEN_NAMES[random.nextInt(GIVEN_NAMES.length)];
            String phone = "010%08d".formatted(random.nextInt(100_000_000));
            Instant joinedAt = BASE_TIME.plus(Duration.ofHours(random.nextInt(300 * 24)));
            members.save(Member.join(email, hash, name, phone, joinedAt));
        }
    }
}
