import assert from 'node:assert/strict';
import { test } from 'node:test';
import { checkoutHref, itemsParam, parseItems } from './checkout.ts';

test('품목을 번호:수량 형식으로 잇는다', () => {
  assert.equal(
    itemsParam([
      { variantId: 12, quantity: 2 },
      { variantId: 15, quantity: 1 },
    ]),
    '12:2,15:1',
  );
});

test('번호:수량 형식을 품목으로 읽는다', () => {
  assert.deepEqual(parseItems('12:2,15:1'), [
    { variantId: 12, quantity: 2 },
    { variantId: 15, quantity: 1 },
  ]);
});

test('형식이 틀리거나 수량이 범위를 벗어나거나 번호가 겹치면 null이다', () => {
  assert.equal(parseItems(undefined), null);
  assert.equal(parseItems(null), null);
  assert.equal(parseItems(''), null);
  assert.equal(parseItems('12'), null);
  assert.equal(parseItems('12:0'), null);
  assert.equal(parseItems('12:11'), null);
  assert.equal(parseItems('a:1'), null);
  assert.equal(parseItems('12:1,12:2'), null);
  assert.equal(parseItems('12:1,'), null);
});

test('품목은 50개까지 받는다', () => {
  const join = (count: number) =>
    Array.from({ length: count }, (_, i) => `${i + 1}:1`).join(',');
  assert.equal(parseItems(join(51)), null);
  const items = parseItems(join(50));
  assert.ok(items);
  assert.equal(items.length, 50);
  assert.deepEqual(items[49], { variantId: 50, quantity: 1 });
});

test('주문서 주소는 장바구니에서 왔을 때만 from=cart를 붙인다', () => {
  assert.equal(checkoutHref([{ variantId: 12, quantity: 2 }], true), '/checkout?items=12:2&from=cart');
  assert.equal(checkoutHref([{ variantId: 12, quantity: 2 }], false), '/checkout?items=12:2');
});
