import Link from 'next/link';
import type { ReactNode } from 'react';
import { SectionHeader } from '@/components/ui/SectionHeader';

export type MyPageMenu = 'orders' | 'reviews' | 'wishes' | 'size' | 'profile' | 'addresses' | 'withdraw';

const MENU: { key: MyPageMenu; href: string; text: string }[] = [
  { key: 'orders', href: '/mypage/orders', text: '주문내역' },
  { key: 'reviews', href: '/mypage/reviews', text: '내 후기' },
  { key: 'wishes', href: '/mypage/wishes', text: '찜 목록' },
  { key: 'size', href: '/mypage/size', text: '사이즈 관리' },
  { key: 'profile', href: '/mypage/profile', text: '회원정보 수정' },
  { key: 'addresses', href: '/mypage/addresses', text: '배송지 관리' },
  { key: 'withdraw', href: '/mypage/withdraw', text: '회원 탈퇴' },
];

type Props = {
  /** 지금 보고 있는 메뉴. 마이페이지 첫 화면에서는 비운다 */
  active?: MyPageMenu;
  children: ReactNode;
};

/** 피그마 마이페이지 틀(11:548). 왼쪽 메뉴 180, 간격 48, 오른쪽 본문. */
export function MyPageLayout({ active, children }: Props) {
  return (
    <div className="flex items-start gap-12 pb-10">
      <aside className="flex w-[180px] shrink-0 flex-col gap-7">
        <SectionHeader label="MY" title="마이페이지" />
        <nav aria-label="마이페이지 메뉴">
          <ul className="flex flex-col gap-3 text-small text-muted">
            {MENU.map((m) => (
              <li key={m.key}>
                <Link href={m.href} aria-current={m.key === active ? 'page' : undefined}
                      className="hover:text-brand aria-[current=page]:font-bold aria-[current=page]:text-brand">
                  {m.text}
                </Link>
              </li>
            ))}
          </ul>
        </nav>
      </aside>
      <main className="flex min-w-0 flex-1 flex-col gap-10">{children}</main>
    </div>
  );
}

type HeadingProps = {
  /** 영문 라벨. 예: PROFILE */
  label: string;
  title: string;
  /** 제목 줄 오른쪽에 둘 것 */
  aside?: ReactNode;
};

/** 마이페이지 본문 제목. SectionHeader(40:1300)와 같은 모양이고 제목이 h1이다. */
export function MyPageHeading({ label, title, aside }: HeadingProps) {
  return (
    <div className="flex items-end justify-between gap-6">
      <div className="flex flex-col gap-1.5">
        <p className="font-display text-[13px] font-bold text-brand">{label}</p>
        <h1 className="text-display font-bold">{title}</h1>
      </div>
      {aside}
    </div>
  );
}
