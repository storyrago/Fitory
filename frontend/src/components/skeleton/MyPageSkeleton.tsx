import type { ReactNode } from 'react';
import { LoadingMain } from './LoadingMain';
import { TitleSkeleton } from './TitleSkeleton';

const MENU = ['주문내역', '내 후기', '찜 목록', '사이즈 관리', '회원정보 수정', '배송지 관리', '회원 탈퇴'];

/** 피그마 마이페이지 틀(29:2357): 왼쪽 메뉴 180 + 본문. 메뉴는 링크가 아닌 글자로 그린다. */
export function MyPageSkeleton({ children }: { children: ReactNode }) {
  return (
    <LoadingMain className="flex items-start gap-12 pb-10">
      <div className="flex w-[180px] shrink-0 flex-col gap-7">
        <TitleSkeleton label="MY" title="마이페이지" />
        <ul className="flex flex-col gap-3 text-small text-muted">
          {MENU.map((m) => (
            <li key={m}>{m}</li>
          ))}
        </ul>
      </div>
      <div className="flex min-w-0 flex-1 flex-col">{children}</div>
    </LoadingMain>
  );
}
