import Link from 'next/link';
import { CATEGORIES } from '@/lib/categories';
import { productListHref } from '@/lib/query';

const MENU = [
  ...CATEGORIES.map((c) => ({ href: productListHref({ category: c.code }), text: c.name })),
  { href: '/best', text: '베스트' },
  { href: '/picks', text: '이건 어때요?' },
];

/** 피그마 Footer(40:1498). */
export default function Footer() {
  return (
    <footer className="flex flex-col gap-2 bg-brand px-[120px] py-14 text-white">
      <p className="font-display text-[120px] leading-none font-black text-lime">FITORY</p>
      <p className="text-caption">구매 기록이 곧 내 사이즈 기록인 쇼핑몰</p>
      {/* 상단 내비와 이름이 겹치지 않게 한다. e2e가 '카테고리'·'둘러보기'로 내비를 찾는다 */}
      <nav aria-label="사이트 메뉴" className="text-caption">
        {MENU.map((m, i) => (
          <span key={m.href}>
            {i > 0 && <span aria-hidden="true"> · </span>}
            <Link href={m.href}>{m.text}</Link>
          </span>
        ))}
      </nav>
    </footer>
  );
}
