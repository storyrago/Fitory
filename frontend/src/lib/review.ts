import { FIT_FEEDBACK_CHOICES, type FitFeedback } from './size.ts';
import type { ErrorBody } from './types';

export type ReviewPhoto = { objectKey: string; url: string };

export type Review = {
  id: number;
  orderId: number;
  orderLineId: number;
  productId: number;
  brandName: string;
  productName: string;
  sizeLabel: string;
  rating: number;
  content: string;
  fit: FitFeedback | null;
  photos: ReviewPhoto[];
  authorName: string;
  createdAt: string;
  edited: boolean;
  hidden: boolean;
};

export type ReviewPage = { items: Review[]; totalCount: number; totalPages: number; page: number };

export type LineStatus = 'WRITABLE' | 'WRITTEN' | 'CANCELLED';

export type LineReview = { orderLineId: number; status: LineStatus; reviewId: number | null };

export type PhotoUploadStart = { objectKey: string; uploadUrl: string; expiresAt: string };

/** 주문 상세의 줄 하나에 둘 버튼. pending은 확정 이벤트가 아직 review에 닿지 않은 줄이다. */
export type ReviewAction = { kind: 'write' } | { kind: 'edit'; reviewId: number } | { kind: 'none' } | { kind: 'pending' };

export const MAX_PHOTOS = 3;
export const MAX_PHOTO_BYTES = 5 * 1024 * 1024;
export const ALLOWED_PHOTO_TYPES = ['image/jpeg', 'image/png', 'image/webp'];
export const CONTENT_MIN = 10;
export const CONTENT_MAX = 1000;
/** 주문 상세에서 자격이 아직 없는 줄을 다시 묻는 간격과 횟수(설계서 7장). */
export const POLL_MS = 2000;
export const POLL_LIMIT = 5;
export const HIDDEN_NOTICE = '주문이 취소되어 다른 사람에게 보이지 않아요';
export const UPLOAD_FAILED_TEXT = '사진을 올리지 못했어요. 다시 저장해 주세요';
export const RETRY_TEXT = '잠시 후 다시 시도해 주세요';

export function reviewAction(orderLineId: number, statuses: LineReview[]): ReviewAction {
  const line = statuses.find((s) => s.orderLineId === orderLineId);
  if (!line) {
    return { kind: 'pending' };
  }
  if (line.status === 'WRITTEN' && line.reviewId !== null) {
    return { kind: 'edit', reviewId: line.reviewId };
  }
  return line.status === 'WRITABLE' ? { kind: 'write' } : { kind: 'none' };
}

export function missingLines(orderLineIds: number[], statuses: LineReview[]): number[] {
  const known = new Set(statuses.map((s) => s.orderLineId));
  return orderLineIds.filter((id) => !known.has(id));
}

const DATE_PARTS = new Intl.DateTimeFormat('en-CA', {
  timeZone: 'Asia/Seoul',
  year: '2-digit',
  month: '2-digit',
  day: '2-digit',
});

/** 한국 시간 기준 yy.mm.dd. 서버와 브라우저의 시간대가 달라도 같은 값이 나온다. */
export function reviewDate(iso: string): string {
  const parts = Object.fromEntries(DATE_PARTS.formatToParts(new Date(iso)).map((p) => [p.type, p.value]));
  return `${parts.year}.${parts.month}.${parts.day}`;
}

export function fitText(fit: FitFeedback | null): string | null {
  return FIT_FEEDBACK_CHOICES.find((c) => c.value === fit)?.label ?? null;
}

export function stars(rating: number): string {
  return '★'.repeat(rating) + '☆'.repeat(5 - rating);
}

/** 서버(ReviewRules)와 같이 앞뒤 공백을 빼고 코드 포인트로 센다. */
export function contentCount(text: string): number {
  return [...text.trim()].length;
}

export function reviewFormErrors(input: { rating: number; content: string }): Record<string, string> {
  const errors: Record<string, string> = {};
  if (input.rating < 1 || input.rating > 5) {
    errors.rating = '별점을 골라 주세요.';
  }
  const count = contentCount(input.content);
  if (count < CONTENT_MIN || count > CONTENT_MAX) {
    errors.content = `후기는 ${CONTENT_MIN}자 이상 ${CONTENT_MAX}자 이하로 써 주세요.`;
  }
  return errors;
}

export function photoFileError(file: { type: string; size: number }): string | null {
  if (!ALLOWED_PHOTO_TYPES.includes(file.type)) {
    return 'jpg, png, webp 사진만 올릴 수 있어요.';
  }
  if (file.size > MAX_PHOTO_BYTES) {
    return '사진은 한 장에 5MB까지 올릴 수 있어요.';
  }
  return null;
}

/** 더 보기 사이에 새 후기가 생기면 다음 페이지 첫 항목이 앞 페이지와 겹친다. 겹친 것은 뺀다. */
export function appendReviews(current: Review[], next: Review[]): Review[] {
  const seen = new Set(current.map((r) => r.id));
  return [...current, ...next.filter((r) => !seen.has(r.id))];
}

export function reviewErrorText(status: number, error: ErrorBody): string {
  switch (error.code) {
    case 'REVIEW_LINE_CANCELLED':
      return '취소된 상품은 후기를 쓸 수 없어요';
    case 'REVIEW_ALREADY_EXISTS':
      return '이미 후기를 썼어요';
    case 'REVIEW_HIDDEN':
      return HIDDEN_NOTICE;
    case 'PHOTO_NOT_UPLOADED':
    case 'PHOTO_NOT_OWNED':
      return UPLOAD_FAILED_TEXT;
  }
  if (status === 0 || status >= 500) {
    return RETRY_TEXT;
  }
  return error.message;
}

export type ReviewSummary = {
  count: number;
  averageRating: number | null;
  fit: { total: number; loose: number; good: number; tight: number };
};

/** "★ 4.3 (27개)". 후기가 없으면 null이고 화면은 요약 줄을 그리지 않는다. */
export function summaryHeadline(summary: ReviewSummary): string | null {
  if (summary.count === 0 || summary.averageRating === null) {
    return null;
  }
  return `★ ${summary.averageRating.toFixed(1)} (${summary.count}개)`;
}

/** 작음, 잘 맞음, 큼 순서. 반올림이라 합이 100이 아닐 수 있다. 핏을 고른 후기가 없으면 null. */
export function fitSummary(fit: ReviewSummary['fit']): string | null {
  if (fit.total === 0) {
    return null;
  }
  const pct = (n: number) => Math.round((n * 100) / fit.total);
  return `작음 ${pct(fit.tight)}% / 잘 맞음 ${pct(fit.good)}% / 큼 ${pct(fit.loose)}% (핏 표시 ${fit.total}개 중)`;
}
