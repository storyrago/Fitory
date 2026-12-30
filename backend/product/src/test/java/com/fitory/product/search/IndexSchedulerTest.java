package com.fitory.product.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fitory.product.support.OpenSearchIntegrationTest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class IndexSchedulerTest extends OpenSearchIntegrationTest {

    private static final Optional<IndexInfo> UP_TO_DATE =
            Optional.of(new IndexInfo("products-1", IndexDefinition.SCHEMA_VERSION));

    @Autowired
    IndexRebuilder realRebuilder;

    private final IndexRebuilder rebuilder = mock(IndexRebuilder.class);
    private final OpenSearchClient client = mock(OpenSearchClient.class);
    private final Clock clock = mock(Clock.class);
    private Instant now = Instant.parse("2026-12-30T00:00:00Z");

    @BeforeEach
    void setUp() {
        when(clock.instant()).thenAnswer(call -> now);
        when(rebuilder.start()).thenReturn(true);
    }

    @Test
    void 별칭이_없거나_구조_버전이_다르면_다시_만든다() {
        IndexScheduler scheduler = scheduler(openSearch, realRebuilder, true);
        assertThat(scheduler.needsRebuild()).isTrue();

        openSearch.createIndex("products-1", Map.of()); // _meta가 없으면 버전은 0이다
        openSearch.pointAlias("products-1");
        assertThat(scheduler.needsRebuild()).isTrue();

        realRebuilder.rebuild();
        assertThat(scheduler.needsRebuild()).isFalse();
    }

    @Test
    void 어제_만든_색인도_다시_만들지_않는다() {
        realRebuilder.rebuild();
        String name = openSearch.current().orElseThrow().name();
        now = Instant.now().plus(Duration.ofDays(1));

        scheduler(openSearch, rebuilder, true).check();

        verify(rebuilder, never()).start();
        assertThat(openSearch.current()).map(IndexInfo::name).contains(name);
    }

    @Test
    void 닿지_않으면_다시_만들지_않는다() {
        when(client.current()).thenThrow(new SearchUnavailableException("연결 실패"));
        IndexScheduler scheduler = scheduler(client, rebuilder, true);

        assertThat(scheduler.needsRebuild()).isFalse();
        scheduler.check();

        verify(rebuilder, never()).start();
    }

    @Test
    void 실패가_이어지면_30초부터_두_배씩_최대_30분까지_기다린다() {
        when(client.current()).thenReturn(Optional.empty());
        IndexScheduler scheduler = scheduler(client, rebuilder, true);
        scheduler.check();
        int started = 1;
        verify(rebuilder, times(started)).start();

        for (int seconds : new int[] {30, 60, 120, 240, 480, 960, 1800, 1800}) {
            now = now.plusSeconds(seconds - 1);
            scheduler.check();
            verify(rebuilder, times(started)).start();

            now = now.plusSeconds(1);
            scheduler.check();
            verify(rebuilder, times(++started)).start();
        }
    }

    @Test
    void 성공하면_간격이_처음으로_돌아가고_닿지_않는_것은_성공으로_치지_않는다() {
        when(client.current()).thenReturn(Optional.empty());
        IndexScheduler scheduler = scheduler(client, rebuilder, true);
        scheduler.check();
        now = now.plusSeconds(30);
        scheduler.check(); // 두 번째. 다음은 60초 뒤다
        verify(rebuilder, times(2)).start();

        when(client.current()).thenThrow(new SearchUnavailableException("연결 실패")).thenReturn(Optional.empty());
        now = now.plusSeconds(30);
        scheduler.check();
        scheduler.check();
        verify(rebuilder, times(2)).start();

        when(client.current()).thenReturn(UP_TO_DATE).thenReturn(Optional.empty());
        scheduler.check();
        scheduler.check();
        verify(rebuilder, times(3)).start();
    }

    @Test
    void 이미_도는_중이면_간격을_늘리지_않는다() {
        when(client.current()).thenReturn(Optional.empty());
        when(rebuilder.start()).thenReturn(false, true);
        IndexScheduler scheduler = scheduler(client, rebuilder, true);

        scheduler.check();
        scheduler.check();

        verify(rebuilder, times(2)).start();
    }

    @Test
    void jobs_enabled가_false면_스케줄로_돌지_않는다() {
        when(client.current()).thenReturn(Optional.empty());

        scheduler(client, rebuilder, false).run();
        verify(rebuilder, never()).start();

        scheduler(client, rebuilder, true).run();
        verify(rebuilder).start();
    }

    private IndexScheduler scheduler(OpenSearchClient client, IndexRebuilder rebuilder, boolean jobsEnabled) {
        return new IndexScheduler(client, rebuilder, new SearchProperties("", Duration.ofSeconds(1),
                Duration.ofSeconds(1), Duration.ofSeconds(30), jobsEnabled, Duration.ofSeconds(1), 500, 1000,
                Duration.ofSeconds(30)), clock);
    }
}
