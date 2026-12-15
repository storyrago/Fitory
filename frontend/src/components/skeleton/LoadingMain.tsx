import type { ReactNode } from 'react';

/**
 * 로딩 화면의 바깥 틀. 화면 읽기 프로그램에는 "불러오는 중"만 알리고 뼈대는 숨긴다.
 * 뼈대에 실제 화면과 같은 제목·버튼 이름이 있어도 역할(role)로는 찾히지 않게 하려는 것이다.
 */
export function LoadingMain({ className, children }: { className?: string; children: ReactNode }) {
  return (
    <main aria-busy="true">
      <p role="status" className="sr-only">
        불러오는 중입니다
      </p>
      <div aria-hidden="true" className={className}>
        {children}
      </div>
    </main>
  );
}
