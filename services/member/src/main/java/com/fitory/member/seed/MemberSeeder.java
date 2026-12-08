package com.fitory.member.seed;

import com.fitory.member.domain.Member;
import com.fitory.member.domain.MemberRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Random;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 개발 환경에서 가상 회원, 테스트 계정, 시연 회원을 만든다. 난수 기준값을 고정해 매번 같은 데이터가 나온다.
 * 4단계가 끝나면 DB 덤프로 대체하고 이 클래스를 삭제한다.
 */
@Component
@Profile("dev")
public class MemberSeeder implements ApplicationRunner {

    static final String TEST_EMAIL = "test@fitory.com";
    static final String TEST_PASSWORD = "Test1234!";

    /** 사이즈 추천 시연용 회원(2-A). 비밀번호는 테스트 계정과 같다. 이메일은 order와 size의 시드가 쓴다. */
    record DemoMember(String email, String name, String phone) {}

    static final List<DemoMember> DEMO_MEMBERS = List.of(
            // 평소 사이즈도 구매 기록도 없다. 가입 직후 화면을 보여 준다
            new DemoMember("demo-none@fitory.com", "새로온회원", "01020260001"),
            // 평소 사이즈만 있다. size 시드가 넣는다
            new DemoMember("demo-usual@fitory.com", "평소사이즈회원", "01020260002"),
            // 여러 벌을 샀다. order 시드가 확정 주문과 이벤트를 넣는다
            new DemoMember("demo-multi@fitory.com", "여러벌회원", "01020260003"));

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
        // 가상 회원, 테스트 계정, 시연 회원은 모두 같은 비밀번호 해시를 쓴다
        String hash = encoder.encode(TEST_PASSWORD);
        // 관리자 계정이 먼저 만들어질 수 있으므로 회원 수가 아니라 테스트 계정으로 판단한다
        if (!members.existsByEmail(TEST_EMAIL)) {
            seedTestAndVirtualMembers(hash);
        }
        // 2-A 이전에 만든 DB에도 시연 회원은 들어가야 하므로 따로 확인한다
        for (DemoMember demo : DEMO_MEMBERS) {
            if (!members.existsByEmail(demo.email())) {
                members.save(Member.join(demo.email(), hash, demo.name(), demo.phone(), BASE_TIME));
            }
        }
    }

    private void seedTestAndVirtualMembers(String hash) {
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
