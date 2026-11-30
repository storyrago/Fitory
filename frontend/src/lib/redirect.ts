/** 로그인 후 돌아갈 주소. 사이트 내부 경로만 허용해 외부 사이트로 보내는 데 악용되지 않게 한다. */
export function safeRedirect(value: string | undefined | null): string {
  if (!value || !value.startsWith('/') || value.startsWith('//') || value.includes('\\')) {
    return '/';
  }
  return value;
}
