import assert from 'node:assert/strict';
import { test } from 'node:test';
import {
  appendReviews,
  fitSummary,
  contentCount,
  fitText,
  HIDDEN_NOTICE,
  missingLines,
  photoFileError,
  RETRY_TEXT,
  reviewAction,
  reviewDate,
  reviewErrorText,
  reviewFormErrors,
  stars,
  summaryHeadline,
  UPLOAD_FAILED_TEXT,
  type LineReview,
  type Review,
} from './review.ts';

const statuses: LineReview[] = [
  { orderLineId: 10, status: 'WRITABLE', reviewId: null },
  { orderLineId: 11, status: 'WRITTEN', reviewId: 3 },
  { orderLineId: 12, status: 'CANCELLED', reviewId: null },
];

function review(id: number): Review {
  return {
    id, orderId: 7, orderLineId: 10, productId: 5, brandName: '브랜드A', productName: '반팔티', sizeLabel: 'L',
    rating: 5, content: '좋아요 좋아요 좋아요', fit: null, photos: [], authorName: '김*수',
    createdAt: '2026-12-11T10:00:00Z', edited: false, hidden: false,
  };
}

test('줄의 후기 상태로 버튼을 정한다', () => {
  assert.deepEqual(reviewAction(10, statuses), { kind: 'write' });
  assert.deepEqual(reviewAction(11, statuses), { kind: 'edit', reviewId: 3 });
  assert.deepEqual(reviewAction(12, statuses), { kind: 'none' });
  assert.deepEqual(reviewAction(13, statuses), { kind: 'pending' });
});

test('상태 목록에 아직 없는 줄을 찾는다', () => {
  assert.deepEqual(missingLines([10, 11, 13, 14], statuses), [13, 14]);
  assert.deepEqual(missingLines([10, 11], statuses), []);
});

test('날짜는 한국 시간 yy.mm.dd다', () => {
  assert.equal(reviewDate('2026-12-11T10:00:00Z'), '26.12.11');
  // UTC 15시는 한국 시간으로 다음 날 0시다
  assert.equal(reviewDate('2026-12-31T15:00:00Z'), '27.01.01');
});

test('핏과 별점을 글자로 바꾼다', () => {
  assert.equal(fitText('LOOSE'), '큼');
  assert.equal(fitText('GOOD'), '잘 맞음');
  assert.equal(fitText('TIGHT'), '작음');
  assert.equal(fitText(null), null);
  assert.equal(stars(5), '★★★★★');
  assert.equal(stars(3), '★★★☆☆');
});

test('글자 수는 앞뒤 공백을 빼고 이모지도 한 글자로 센다', () => {
  assert.equal(contentCount('  가나다  '), 3);
  assert.equal(contentCount('👍👍'), 2);
});

test('별점과 글 길이를 저장 전에 본다', () => {
  assert.deepEqual(reviewFormErrors({ rating: 5, content: '열 글자가 넘는 후기입니다' }), {});
  assert.deepEqual(reviewFormErrors({ rating: 0, content: '짧다' }), {
    rating: '별점을 골라 주세요.',
    content: '후기는 10자 이상 1000자 이하로 써 주세요.',
  });
  assert.deepEqual(Object.keys(reviewFormErrors({ rating: 1, content: '가'.repeat(1001) })), ['content']);
});

test('사진 형식과 크기를 고를 때 본다', () => {
  assert.equal(photoFileError({ type: 'image/png', size: 1000 }), null);
  assert.equal(photoFileError({ type: 'image/gif', size: 1000 }), 'jpg, png, webp 사진만 올릴 수 있어요.');
  assert.equal(photoFileError({ type: 'image/jpeg', size: 5 * 1024 * 1024 + 1 }), '사진은 한 장에 5MB까지 올릴 수 있어요.');
});

test('더 보기로 받은 후기를 겹치지 않게 이어 붙인다', () => {
  assert.deepEqual(appendReviews([review(3), review(2)], [review(2), review(1)]).map((r) => r.id), [3, 2, 1]);
});

test('오류 코드에 맞는 문구를 고른다', () => {
  const body = (code: string, message = '서버 문구') => ({ code, message, fieldErrors: [] });
  assert.equal(reviewErrorText(409, body('REVIEW_LINE_CANCELLED')), '취소된 상품은 후기를 쓸 수 없어요');
  assert.equal(reviewErrorText(409, body('REVIEW_ALREADY_EXISTS')), '이미 후기를 썼어요');
  assert.equal(reviewErrorText(409, body('REVIEW_HIDDEN')), HIDDEN_NOTICE);
  assert.equal(reviewErrorText(400, body('PHOTO_NOT_UPLOADED')), UPLOAD_FAILED_TEXT);
  assert.equal(reviewErrorText(400, body('PHOTO_NOT_OWNED')), UPLOAD_FAILED_TEXT);
  assert.equal(reviewErrorText(503, body('DEPENDENCY_UNAVAILABLE')), RETRY_TEXT);
  assert.equal(reviewErrorText(0, body('SERVICE_UNAVAILABLE')), RETRY_TEXT);
  assert.equal(reviewErrorText(400, body('INVALID_INPUT', '입력값을 확인해 주세요.')), '입력값을 확인해 주세요.');
});

test('후기 요약 줄을 만든다', () => {
  assert.equal(summaryHeadline({ count: 27, averageRating: 4.3, fit: { total: 0, loose: 0, good: 0, tight: 0 } }),
    '★ 4.3 (27개)');
  assert.equal(summaryHeadline({ count: 3, averageRating: 5, fit: { total: 0, loose: 0, good: 0, tight: 0 } }),
    '★ 5.0 (3개)');
  assert.equal(summaryHeadline({ count: 0, averageRating: null, fit: { total: 0, loose: 0, good: 0, tight: 0 } }),
    null);
});

test('핏 비율은 작음, 잘 맞음, 큼 순서다', () => {
  assert.equal(fitSummary({ total: 20, loose: 4, good: 14, tight: 2 }),
    '작음 10% / 잘 맞음 70% / 큼 20% (핏 표시 20개 중)');
  assert.equal(fitSummary({ total: 0, loose: 0, good: 0, tight: 0 }), null);
});
