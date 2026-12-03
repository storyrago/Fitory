import type { FailureReason, OrderStatus, OrderSummary } from './types';

const STATUS: Record<OrderStatus, string> = {
  PROCESSING: '처리 중',
  CONFIRMED: '주문 완료',
  FAILED: '주문 실패',
  CANCELLED: '취소 완료',
};

const FAILURE: Record<FailureReason, string> = {
  OUT_OF_STOCK: '재고가 부족해 주문하지 못했습니다',
  PAYMENT_DECLINED: '결제가 거절되었습니다',
  TIMEOUT: '주문 처리에 실패했습니다. 결제가 되었다면 자동으로 취소됩니다',
};

export function statusText(status: OrderStatus): string {
  return STATUS[status];
}

export function failureMessage(reason: FailureReason | null): string {
  return reason ? FAILURE[reason] : '주문에 실패했습니다.';
}

/** 주문내역 목록의 상태 문구. 일부만 취소된 주문은 CONFIRMED지만 "부분 취소"로 보여 준다. */
export function listStatusText(order: OrderSummary): string {
  return order.partiallyCancelled ? '부분 취소' : statusText(order.status);
}
