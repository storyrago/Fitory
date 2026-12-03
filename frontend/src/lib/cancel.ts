import type { CancelLine, CancelReason, Cancellation, CancellationStatus } from './types';

export const REASONS: { code: CancelReason; label: string }[] = [
  { code: 'CHANGED_MIND', label: '단순 변심' },
  { code: 'WRONG_SIZE_OR_COLOR', label: '사이즈·색상을 잘못 선택' },
  { code: 'WRONG_PRODUCT', label: '다른 상품을 잘못 주문' },
  { code: 'FOUND_CHEAPER', label: '더 저렴한 곳을 찾음' },
  { code: 'OTHER', label: '기타' },
];

const STATUS: Record<CancellationStatus, string> = {
  REQUESTED: '신청됨',
  APPROVED: '취소 처리 중',
  COMPLETED: '취소 완료',
  REJECTED: '거절됨',
  WITHDRAWN: '철회함',
};

export const ADMIN_TABS: { status: CancellationStatus; label: string }[] = [
  { status: 'REQUESTED', label: '대기' },
  { status: 'APPROVED', label: '처리 중' },
  { status: 'COMPLETED', label: '완료' },
  { status: 'REJECTED', label: '거절' },
  { status: 'WITHDRAWN', label: '철회' },
];

export const SHIPPING_DEDUCTED_NOTICE = '남은 상품 금액이 50,000원 미만이 되어 배송비 3,000원을 빼고 환불됩니다';

const MAX_DETAIL = 200;

export function reasonText(code: CancelReason): string {
  return REASONS.find((r) => r.code === code)?.label ?? code;
}

export function cancellationStatusText(status: CancellationStatus): string {
  return STATUS[status];
}

/** 화면의 줄별 선택 수량에서 신청할 줄만 고른다. */
export function selectedLines(quantities: Record<number, number>): CancelLine[] {
  return Object.entries(quantities)
    .map(([id, quantity]) => ({ orderLineId: Number(id), quantity }))
    .filter((l) => l.quantity > 0)
    .sort((a, b) => a.orderLineId - b.orderLineId);
}

/** 서버에 보내기 전에 화면에서 거르는 오류. 수량 한도는 선택지가 막는다. */
export function cancelFormError(lines: CancelLine[], reasonCode: CancelReason | '', reasonDetail: string): string | null {
  if (lines.length === 0) {
    return '취소할 상품의 수량을 선택해 주세요.';
  }
  if (reasonCode === '') {
    return '취소 사유를 선택해 주세요.';
  }
  if (reasonCode === 'OTHER') {
    if (reasonDetail.trim() === '') {
      return '취소 사유를 입력해 주세요.';
    }
    if (reasonDetail.trim().length > MAX_DETAIL) {
      return '취소 사유는 200자 이하로 입력해 주세요.';
    }
  }
  return null;
}

/** 승인되어 환불과 재고 복구가 진행 중인 건이 있는가. 있으면 화면이 상태를 다시 조회한다. */
export function hasProcessingCancellation(cancellations: Cancellation[]): boolean {
  return cancellations.some((c) => c.status === 'APPROVED');
}
