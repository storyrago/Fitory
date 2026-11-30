import type { ErrorBody } from './types';

export type ApiResult<T> = { ok: true; data: T } | { ok: false; status: number; error: ErrorBody };

const SERVICE_DOWN: ErrorBody = {
  code: 'SERVICE_UNAVAILABLE',
  message: '잠시 후 다시 시도해 주세요.',
  fieldErrors: [],
};

/** 브라우저에서 nginx를 거쳐 API를 호출한다. 같은 출처이므로 쿠키가 자동으로 붙는다. */
export async function request<T = void>(method: string, path: string, body?: unknown): Promise<ApiResult<T>> {
  let res: Response;
  try {
    res = await fetch(path, {
      method,
      headers: body === undefined ? undefined : { 'Content-Type': 'application/json' },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    return { ok: false, status: 0, error: SERVICE_DOWN };
  }
  if (res.ok) {
    const data = res.status === 204 ? undefined : await res.json();
    return { ok: true, data: data as T };
  }
  // 서비스가 내려가 nginx가 502를 돌려준 경우에는 본문이 공통 오류 형식이 아니다
  const error: ErrorBody | null = await res.json().catch(() => null);
  if (!error || !error.code) {
    return { ok: false, status: res.status, error: SERVICE_DOWN };
  }
  return { ok: false, status: res.status, error: { ...error, fieldErrors: error.fieldErrors ?? [] } };
}

/** 입력란 이름별 첫 번째 오류 문구. */
export function fieldErrors(error: ErrorBody): Record<string, string> {
  const map: Record<string, string> = {};
  for (const f of error.fieldErrors) {
    if (!(f.field in map)) {
      map[f.field] = f.message;
    }
  }
  return map;
}

/** 로그인이 만료됐으면 안내하고 로그인 화면으로 보낸다. 로그인하면 지금 화면으로 돌아온다. */
export function redirectToLoginIfExpired(result: ApiResult<unknown>): boolean {
  if (result.ok || result.status !== 401 || result.error.code !== 'LOGIN_REQUIRED') {
    return false;
  }
  window.alert('로그인이 필요합니다. 로그인 화면으로 이동합니다.');
  window.location.href = `/login?redirect=${encodeURIComponent(window.location.pathname)}`;
  return true;
}
