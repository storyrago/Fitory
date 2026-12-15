package com.fitory.product.infra.kafka;

import com.fitory.product.infra.OutboxProperties;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 발행한 지 보관 기간이 지난 아웃박스 행을 지운다. 보내지 못한 행은 기간과 상관없이 남긴다. */
@Component
public class OutboxCleaner {

    private static final Logger log = LoggerFactory.getLogger(OutboxCleaner.class);

    private final JdbcClient jdbc;
    private final OutboxProperties props;
    private final Clock clock;

    public OutboxCleaner(JdbcClient jdbc, OutboxProperties props, Clock clock) {
        this.jdbc = jdbc;
        this.props = props;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${fitory.outbox.cleanup-delay}", initialDelayString = "${fitory.outbox.cleanup-delay}")
    void run() {
        int deleted = deletePublished();
        if (deleted > 0) {
            log.info("발행한 지 {}가 지난 찜 이벤트 {}건을 지웠습니다", props.retention(), deleted);
        }
    }

    public int deletePublished() {
        OffsetDateTime before = OffsetDateTime.ofInstant(clock.instant().minus(props.retention()), ZoneOffset.UTC);
        return jdbc.sql("DELETE FROM product_outbox WHERE published_at < ?").param(before).update();
    }
}
