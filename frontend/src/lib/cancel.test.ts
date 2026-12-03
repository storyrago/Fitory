import assert from 'node:assert/strict';
import { test } from 'node:test';
import { cancelFormError, cancellationStatusText, hasProcessingCancellation, reasonText, selectedLines } from './cancel.ts';
import type { Cancellation, CancellationStatus } from './types.ts';

test('취소 사유를 한글로 보여 준다', () => {
  assert.equal(reasonText('CHANGED_MIND'), '단순 변심');
  assert.equal(reasonText('WRONG_SIZE_OR_COLOR'), '사이즈·색상을 잘못 선택');
  assert.equal(reasonText('WRONG_PRODUCT'), '다른 상품을 잘못 주문');
  assert.equal(reasonText('FOUND_CHEAPER'), '더 저렴한 곳을 찾음');
  assert.equal(reasonText('OTHER'), '기타');
});

test('취소 상태를 한글로 보여 준다', () => {
  assert.equal(cancellationStatusText('REQUESTED'), '신청됨');
  assert.equal(cancellationStatusText('APPROVED'), '취소 처리 중');
  assert.equal(cancellationStatusText('COMPLETED'), '취소 완료');
  assert.equal(cancellationStatusText('REJECTED'), '거절됨');
  assert.equal(cancellationStatusText('WITHDRAWN'), '철회함');
});

test('수량을 고른 줄만 줄 번호 순서로 신청한다', () => {
  assert.deepEqual(selectedLines({ 12: 0, 11: 2, 15: 1 }), [
    { orderLineId: 11, quantity: 2 },
    { orderLineId: 15, quantity: 1 },
  ]);
});

test('취소 신청 입력을 검사한다', () => {
  const lines = [{ orderLineId: 11, quantity: 1 }];
  assert.equal(cancelFormError([], 'CHANGED_MIND', ''), '취소할 상품의 수량을 선택해 주세요.');
  assert.equal(cancelFormError(lines, '', ''), '취소 사유를 선택해 주세요.');
  assert.equal(cancelFormError(lines, 'OTHER', '   '), '취소 사유를 입력해 주세요.');
  assert.equal(cancelFormError(lines, 'OTHER', 'a'.repeat(201)), '취소 사유는 200자 이하로 입력해 주세요.');
  assert.equal(cancelFormError(lines, 'CHANGED_MIND', ''), null);
});

function cancellation(status: CancellationStatus): Cancellation {
  return {
    id: 1,
    status,
    reasonCode: 'CHANGED_MIND',
    reasonDetail: null,
    refundAmount: 0,
    shippingFeeDeducted: false,
    rejectReason: null,
    requestedAt: '2026-12-03T00:00:00Z',
    decidedAt: null,
    completedAt: null,
    lines: [],
  };
}

test('승인된 취소가 있을 때만 처리 중이다', () => {
  assert.equal(hasProcessingCancellation([]), false);
  assert.equal(hasProcessingCancellation([cancellation('REQUESTED')]), false);
  assert.equal(hasProcessingCancellation([cancellation('COMPLETED'), cancellation('APPROVED')]), true);
});
