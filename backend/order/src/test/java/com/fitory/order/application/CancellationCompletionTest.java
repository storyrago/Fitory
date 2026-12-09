package com.fitory.order.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.order.domain.CancelReason;
import com.fitory.order.support.IntegrationTest;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class CancellationCompletionTest extends IntegrationTest {

    @Autowired
    CancellationService service;

    /** 서비스로 신청하고 SQL로 승인 상태로 바꾼다. */
    private long approvedCancellation(long orderId, long lineId, int quantity) {
        long id = service.request(1, orderId, new CancelCommand(List.of(new CancelLineInput(lineId, quantity)),
                CancelReason.CHANGED_MIND, null)).getId();
        jdbc.sql("UPDATE order_cancellations SET status = 'APPROVED', decided_at = now() WHERE id = ?")
                .param(id).update();
        return id;
    }

    private Map<String, Object> cancellation(long id) {
        return jdbc.sql("SELECT status, completed_at, updated_at FROM order_cancellations WHERE id = ?")
                .param(id).query().singleRow();
    }

    private Map<String, Object> line(long lineId) {
        return jdbc.sql("SELECT cancelled_quantity, cancel_requested_quantity FROM order_lines WHERE id = ?")
                .param(lineId).query().singleRow();
    }

    private String orderStatus(long orderId) {
        return jdbc.sql("SELECT status FROM orders WHERE id = ?").param(orderId).query(String.class).single();
    }

    @Test
    void D1_완료하면_잡아_둔_수량을_취소로_옮기고_주문은_확정_그대로다() {
        long orderId = insertConfirmedOrder(1, new LineSpec(101, 30000, 2));
        long lineId = lineIds(orderId).getFirst();
        long id = approvedCancellation(orderId, lineId, 1);

        service.markCompleted(id);

        Map<String, Object> c = cancellation(id);
        assertThat(c.get("status")).isEqualTo("COMPLETED");
        assertThat(c.get("completed_at")).isNotNull();
        assertThat(line(lineId)).containsEntry("cancelled_quantity", 1).containsEntry("cancel_requested_quantity", 0);
        assertThat(orderStatus(orderId)).isEqualTo("CONFIRMED");
    }

    @Test
    void D2_남은_수량까지_완료하면_주문이_취소된다() {
        long orderId = insertConfirmedOrder(1, new LineSpec(101, 30000, 2));
        long lineId = lineIds(orderId).getFirst();
        service.markCompleted(approvedCancellation(orderId, lineId, 1));

        service.markCompleted(approvedCancellation(orderId, lineId, 1));

        assertThat(line(lineId)).containsEntry("cancelled_quantity", 2).containsEntry("cancel_requested_quantity", 0);
        assertThat(orderStatus(orderId)).isEqualTo("CANCELLED");
    }

    @Test
    void D3_두_번_완료해도_두_번째는_아무것도_바꾸지_않는다() {
        long orderId = insertConfirmedOrder(1, new LineSpec(101, 30000, 2));
        long lineId = lineIds(orderId).getFirst();
        long id = approvedCancellation(orderId, lineId, 1);
        service.markCompleted(id);
        Timestamp updatedAt = (Timestamp) cancellation(id).get("updated_at");

        service.markCompleted(id);

        assertThat(cancellation(id).get("updated_at")).isEqualTo(updatedAt);
        assertThat(line(lineId)).containsEntry("cancelled_quantity", 1).containsEntry("cancel_requested_quantity", 0);
    }

    @Test
    void D4_승인하지_않은_취소는_완료할_수_없다() {
        long orderId = insertConfirmedOrder(1, new LineSpec(101, 30000, 2));
        long lineId = lineIds(orderId).getFirst();
        long id = service.request(1, orderId, new CancelCommand(List.of(new CancelLineInput(lineId, 1)),
                CancelReason.CHANGED_MIND, null)).getId();

        assertThatThrownBy(() -> service.markCompleted(id)).isInstanceOf(IllegalStateException.class);
        assertThat(cancellation(id).get("status")).isEqualTo("REQUESTED");
        assertThat(line(lineId)).containsEntry("cancelled_quantity", 0).containsEntry("cancel_requested_quantity", 1);
    }
}
