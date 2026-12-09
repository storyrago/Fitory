package com.fitory.order.infra.kafka;

import com.fitory.order.domain.OutboxEvent;
import com.fitory.order.domain.OutboxEventRepository;
import com.fitory.order.infra.OutboxProperties;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Limit;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 아웃박스의 이벤트를 order-events로 보낸다. 브로커가 받았다고 답한 뒤에 published_at을 채운다.
 * 보낸 뒤 기록하기 전에 죽으면 다음 주기에 다시 보낸다(최소 한 번 전달). 받는 쪽이 이벤트 번호로 중복을 거른다.
 * 한 건이라도 실패하면 이번 주기를 멈춘다. 같은 주문의 뒤 이벤트가 앞 이벤트를 앞지르지 않게 하기 위해서다.
 * order는 한 대만 뜬다고 본다. 여러 대가 되면 행을 FOR UPDATE SKIP LOCKED로 나눠 가져야 한다.
 */
@Component
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxEventRepository outbox;
    private final KafkaTemplate<String, String> kafka;
    private final TransactionTemplate tx;
    private final OutboxProperties props;
    private final Clock clock;

    public OutboxPublisher(OutboxEventRepository outbox, KafkaTemplate<String, String> kafka, TransactionTemplate tx,
                           OutboxProperties props, Clock clock) {
        this.outbox = outbox;
        this.kafka = kafka;
        this.tx = tx;
        this.props = props;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${fitory.outbox.publish-delay}", initialDelayString = "${fitory.outbox.publish-delay}")
    void run() {
        publishPending();
    }

    /** 보낸 건수를 돌려준다. */
    public int publishPending() {
        List<OutboxEvent> events = outbox.findUnpublished(Limit.of(props.batchSize()));
        int sent = 0;
        for (OutboxEvent event : events) {
            if (!send(event)) {
                break;
            }
            tx.executeWithoutResult(status -> outbox.markPublished(event.getId(), clock.instant()));
            sent++;
        }
        return sent;
    }

    private boolean send(OutboxEvent event) {
        try {
            kafka.send(OrderEventTopics.ORDER_EVENTS, String.valueOf(event.getAggregateId()), event.getPayload())
                    .get(props.sendTimeout().toMillis(), TimeUnit.MILLISECONDS);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (ExecutionException | TimeoutException | RuntimeException e) {
            log.warn("주문 이벤트 {}({}, 주문 {})를 보내지 못했습니다. 다음 주기에 다시 보냅니다: {}",
                    event.getId(), event.getType(), event.getAggregateId(), e.getMessage());
            return false;
        }
    }
}
