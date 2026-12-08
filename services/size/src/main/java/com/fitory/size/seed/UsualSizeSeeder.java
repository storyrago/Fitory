package com.fitory.size.seed;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.OptionalLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * 개발 환경에서 "평소 사이즈만" 시연 회원의 평소 사이즈를 넣는다(설계서 11장). 기준 옷은 넣지 않는다.
 * member 시드가 끝나야 회원 번호를 찾을 수 있으므로 기동을 막지 않고 가상 스레드에서 다시 시도한다(order 시드와 같은 방식).
 * 4단계가 끝나면 DB 덤프로 대체하고 seed 패키지를 삭제한다.
 */
@Component
@Profile("dev")
public class UsualSizeSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(UsualSizeSeeder.class);

    private final MemberDirectory members;
    private final JdbcClient jdbc;
    private final Clock clock;
    private final String demoEmail;
    private final Duration retryInterval;
    private final Duration waitTimeout;

    public UsualSizeSeeder(MemberDirectory members, JdbcClient jdbc, Clock clock,
                           @Value("${fitory.seed.usual-size-member-email}") String demoEmail,
                           @Value("${fitory.seed.retry-interval}") Duration retryInterval,
                           @Value("${fitory.seed.wait-timeout}") Duration waitTimeout) {
        this.members = members;
        this.jdbc = jdbc;
        this.clock = clock;
        this.demoEmail = demoEmail;
        this.retryInterval = retryInterval;
        this.waitTimeout = waitTimeout;
    }

    @Override
    public void run(ApplicationArguments args) {
        Thread.ofVirtual().name("size-seed").start(this::seedWithRetry);
    }

    private void seedWithRetry() {
        long deadline = System.nanoTime() + waitTimeout.toNanos();
        while (true) {
            try {
                if (seedOnce()) {
                    return;
                }
            } catch (RuntimeException e) {
                log.info("시연 회원의 평소 사이즈를 아직 넣을 수 없습니다. 다시 시도합니다: {}", e.getMessage());
            }
            if (System.nanoTime() > deadline) {
                log.warn("{} 동안 {} 회원을 찾지 못해 평소 사이즈를 넣지 않았습니다", waitTimeout, demoEmail);
                return;
            }
            try {
                Thread.sleep(retryInterval);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    /**
     * 회원을 찾았으면 평소 사이즈(상의 L, 바지 32인치, 핏 비움)를 넣고 true. 이미 행이 있으면 사용자가 바꾼 값일 수 있으므로
     * 건드리지 않고 true. 회원을 아직 찾지 못하면 false.
     */
    public boolean seedOnce() {
        OptionalLong memberId = members.memberIdByEmail(demoEmail);
        if (memberId.isEmpty()) {
            return false;
        }
        jdbc.sql("""
                INSERT INTO member_size_profiles (member_id, top_system, top_label, bottom_system, bottom_label,
                                                  usual_fit, updated_at)
                VALUES (?, 'KR_TOP_LETTER', 'L', 'KR_BOTTOM_INCH', '32', NULL, ?)
                ON CONFLICT (member_id) DO NOTHING""")
                .params(memberId.getAsLong(), Timestamp.from(Instant.now(clock)))
                .update();
        return true;
    }
}
