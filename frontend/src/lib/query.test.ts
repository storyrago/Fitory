import assert from 'node:assert/strict';
import { test } from 'node:test';
import { pageWindow, productListHref } from './query.ts';

test('조건을 모두 주소에 담는다', () => {
  assert.equal(
    productListHref({ category: 'TOP', subType: 'SHIRT', sort: 'price_asc', page: 3 }),
    '/products?category=TOP&subType=SHIRT&sort=price_asc&page=3',
  );
});

test('정렬과 페이지를 생략하면 최신순 1페이지다', () => {
  assert.equal(productListHref({ category: 'OUTER' }), '/products?category=OUTER&sort=latest&page=1');
});

test('페이지 번호는 현재 페이지 주변 다섯 개를 보여 준다', () => {
  assert.deepEqual(pageWindow(1, 13), [1, 2, 3, 4, 5]);
  assert.deepEqual(pageWindow(7, 13), [5, 6, 7, 8, 9]);
  assert.deepEqual(pageWindow(13, 13), [9, 10, 11, 12, 13]);
  assert.deepEqual(pageWindow(1, 2), [1, 2]);
  assert.deepEqual(pageWindow(1, 0), []);
});
