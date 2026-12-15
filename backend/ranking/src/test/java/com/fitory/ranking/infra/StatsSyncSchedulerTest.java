package com.fitory.ranking.infra;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fitory.ranking.application.StatsSyncService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class StatsSyncSchedulerTest {

    private final StatsSyncService sync = mock(StatsSyncService.class);
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-15T00:00:00Z"));
    private final StatsSyncScheduler scheduler = new StatsSyncScheduler(sync, clock, Duration.ofMinutes(5));

    @Test
    void 받지_못하면_다음_확인_때_다시_받는다() {
        when(sync.syncOnce()).thenReturn(false, true);

        scheduler.run();
        clock.advance(Duration.ofSeconds(30));
        scheduler.run();

        verify(sync, times(2)).syncOnce();
    }

    @Test
    void 받은_뒤에는_간격이_지날_때까지_다시_받지_않는다() {
        when(sync.syncOnce()).thenReturn(true);

        scheduler.run();
        clock.advance(Duration.ofMinutes(4));
        scheduler.run();
        verify(sync, times(1)).syncOnce();

        clock.advance(Duration.ofMinutes(1));
        scheduler.run();
        verify(sync, times(2)).syncOnce();
    }

    private static final class MutableClock extends Clock {

        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
