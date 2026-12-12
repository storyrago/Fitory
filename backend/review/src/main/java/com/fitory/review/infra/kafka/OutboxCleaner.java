package com.fitory.review.infra.kafka;

import com.fitory.review.domain.OutboxEventRepository;
import com.fitory.review.infra.OutboxProperties;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** 발행한 지 보관 기간이 지난 아웃박스 행을 지운다. 보내지 못한 행은 기간과 상관없이 남긴다. */
@Component
public class OutboxCleaner {

    private static final Logger log = LoggerFactory.getLogger(OutboxCleaner.class);

    private final OutboxEventRepository outbox;
    private final TransactionTemplate tx;
    private final OutboxProperties props;
    private final Clock clock;

    public OutboxCleaner(OutboxEventRepository outbox, TransactionTemplate tx, OutboxProperties props, Clock clock) {
        this.outbox = outbox;
        this.tx = tx;
        this.props = props;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${review.outbox.cleanup-delay}", initialDelayString = "${review.outbox.cleanup-delay}")
    void run() {
        int deleted = deletePublished();
        if (deleted > 0) {
            log.info("발행한 지 {}가 지난 후기 이벤트 {}건을 지웠습니다", props.retention(), deleted);
        }
    }

    public int deletePublished() {
        Integer deleted = tx.execute(status -> outbox.deletePublishedBefore(clock.instant().minus(props.retention())));
        return deleted == null ? 0 : deleted;
    }
}
