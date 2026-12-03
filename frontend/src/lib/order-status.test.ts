import assert from 'node:assert/strict';
import { test } from 'node:test';
import { failureMessage, listStatusText, statusText } from './order-status.ts';
import type { OrderSummary } from './types.ts';

test('주문 상태를 한글로 보여 준다', () => {
  assert.equal(statusText('PROCESSING'), '처리 중');
  assert.equal(statusText('CONFIRMED'), '주문 완료');
  assert.equal(statusText('FAILED'), '주문 실패');
});

test('실패 사유마다 안내 문구가 다르다', () => {
  assert.equal(failureMessage('OUT_OF_STOCK'), '재고가 부족해 주문하지 못했습니다');
  assert.equal(failureMessage('PAYMENT_DECLINED'), '결제가 거절되었습니다');
  assert.equal(failureMessage('TIMEOUT'), '주문 처리에 실패했습니다. 결제가 되었다면 자동으로 취소됩니다');
});

test('실패 사유가 없으면 기본 문구를 보여 준다', () => {
  assert.equal(failureMessage(null), '주문에 실패했습니다.');
});

function summary(partiallyCancelled: boolean): OrderSummary {
  return {
    id: 1,
    status: 'CONFIRMED',
    failureReason: null,
    totalAmount: 50000,
    createdAt: '2026-12-03T00:00:00Z',
    firstProductName: '셔츠',
    lineCount: 1,
    partiallyCancelled,
  };
}

test('취소된 주문과 일부만 취소된 주문의 상태 문구', () => {
  assert.equal(statusText('CANCELLED'), '취소 완료');
  assert.equal(listStatusText(summary(true)), '부분 취소');
  assert.equal(listStatusText(summary(false)), '주문 완료');
});
