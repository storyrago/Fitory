import Link from 'next/link';
import { currentMember } from '@/lib/auth';
import { CATEGORIES } from '@/lib/categories';
import { productListHref } from '@/lib/query';
import LogoutButton from './LogoutButton';
import SearchBox from './SearchBox';

export default async function Header() {
  const member = await currentMember();
  return (
    <header className="header">
      <Link href="/" className="logo">
        Fitory
      </Link>
      <nav aria-label="카테고리" className="categories">
        {CATEGORIES.map((c) => (
          <Link key={c.code} href={productListHref({ category: c.code })}>
            {c.name}
          </Link>
        ))}
      </nav>
      <nav aria-label="둘러보기" className="browse">
        <Link href="/best">베스트</Link>
        <Link href="/picks">이건 어때요?</Link>
      </nav>
      <SearchBox />
      <div className="account">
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
    </header>
  );
}
