import assert from 'node:assert/strict';
import { test } from 'node:test';
import { loginHref, wishText } from './wish.ts';

test('로그인 주소는 돌아올 화면을 담는다', () => {
  assert.equal(loginHref('/products?category=TOP&sort=latest&page=1'),
    '/login?redirect=%2Fproducts%3Fcategory%3DTOP%26sort%3Dlatest%26page%3D1');
});

test('찜 버튼 글자는 하트와 찜 수다', () => {
  assert.equal(wishText(true, 1234), '♥ 1,234');
  assert.equal(wishText(false, 0), '♡ 0');
});
