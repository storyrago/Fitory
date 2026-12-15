/** 로그인한 뒤 path로 돌아온다. 로그인 화면은 safeRedirect로 사이트 안 주소만 받는다. */
export function loginHref(path: string): string {
  return `/login?redirect=${encodeURIComponent(path)}`;
}

export function wishText(wished: boolean, count: number): string {
  return `${wished ? '♥' : '♡'} ${count.toLocaleString('ko-KR')}`;
}
