import Link from 'next/link';
import { currentMember } from '@/lib/auth';
import { CATEGORIES } from '@/lib/categories';
import { productListHref } from '@/lib/query';
import LogoutButton from './LogoutButton';
import SearchBox from './SearchBox';

/** 피그마 Header(5:75). 윗줄은 로고·검색·계정, 아랫줄은 카테고리와 둘러보기. */
export default async function Header() {
  const member = await currentMember();
  return (
    <header className="bg-brand text-white">
      <div className="flex h-[100px] items-center gap-10 px-6">
        <Link href="/" className="font-display text-[34px] leading-none font-black">
          FITORY
        </Link>
        <SearchBox />
        <div className="flex shrink-0 items-center gap-[22px] text-small font-bold">
          {member ? (
            <>
              {member.role === 'ADMIN' && <Link href="/admin/cancellations">관리자</Link>}
              <Link href="/cart">장바구니</Link>
              <Link href="/mypage">마이페이지</Link>
              <LogoutButton />
            </>
          ) : (
            <>
              <Link href="/login">로그인</Link>
              <Link href="/signup">회원가입</Link>
            </>
          )}
        </div>
      </div>
      <div className="flex items-center gap-9 px-6 pt-3 pb-[18px] font-display text-[17px] font-bold">
        <nav aria-label="카테고리" className="flex gap-9">
          {CATEGORIES.map((c) => (
            <Link key={c.code} href={productListHref({ category: c.code })} aria-label={c.name}>
              {c.code}
            </Link>
          ))}
        </nav>
        <span aria-hidden="true" className="h-[18px] w-0.5 bg-white" />
        <nav aria-label="둘러보기" className="flex gap-9">
          <Link href="/best" aria-label="베스트">
            BEST
          </Link>
          <Link href="/picks" aria-label="이건 어때요?">
            PICKS
          </Link>
        </nav>
      </div>
    </header>
  );
}
