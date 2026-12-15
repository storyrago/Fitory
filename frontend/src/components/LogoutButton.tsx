'use client';

export default function LogoutButton({ className }: { className?: string }) {
  async function logout() {
    await fetch('/api/auth/logout', { method: 'POST' });
    // 상단의 로그인 상태를 다시 그리기 위해 새로 불러온다
    window.location.href = '/';
  }

  return (
    <button type="button" className={className} onClick={logout}>
      로그아웃
    </button>
  );
}
