import { headers } from 'next/headers';
import type { ErrorBody } from './types';

const MEMBER_URL = process.env.MEMBER_URL ?? 'http://localhost:8081';
const PRODUCT_URL = process.env.PRODUCT_URL ?? 'http://localhost:8082';
const ORDER_URL = process.env.ORDER_URL ?? 'http://localhost:8083';
const SIZE_URL = process.env.SIZE_URL ?? 'http://localhost:8085';
const REVIEW_URL = process.env.REVIEW_URL ?? 'http://localhost:8086';
const RANKING_URL = process.env.RANKING_URL ?? 'http://localhost:8087';

export class ApiError extends Error {
  constructor(
    public status: number,
    public body: ErrorBody | null,
  ) {
    super(`API ${status}`);
  }
}

/**
 * 서버 렌더링 중에 docker 내부망으로 서비스를 직접 호출한다.
 * 브라우저가 보낸 쿠키와 nginx가 붙인 요청 번호를 그대로 넘긴다.
 * 서비스가 응답하지 않으면 fetch가 던진 오류가 error.tsx까지 올라간다.
 */
async function call<T>(baseUrl: string, path: string): Promise<T> {
  const incoming = await headers();
  const res = await fetch(baseUrl + path, {
    headers: {
      cookie: incoming.get('cookie') ?? '',
      'x-request-id': incoming.get('x-request-id') ?? '',
    },
    cache: 'no-store',
  });
  if (!res.ok) {
    throw new ApiError(res.status, await res.json().catch(() => null));
  }
  return res.json();
}

export function memberApi<T>(path: string): Promise<T> {
  return call<T>(MEMBER_URL, path);
}

export function productApi<T>(path: string): Promise<T> {
  return call<T>(PRODUCT_URL, path);
}

export function orderApi<T>(path: string): Promise<T> {
  return call<T>(ORDER_URL, path);
}

export function sizeApi<T>(path: string): Promise<T> {
  return call<T>(SIZE_URL, path);
}

export function reviewApi<T>(path: string): Promise<T> {
  return call<T>(REVIEW_URL, path);
}

export function rankingApi<T>(path: string): Promise<T> {
  return call<T>(RANKING_URL, path);
}
