import assert from 'node:assert/strict';
import { test } from 'node:test';
import { failureMessage, statusText } from './order-status.ts';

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
