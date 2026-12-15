import Link from 'next/link';
import { currentMember } from '@/lib/auth';
import { CATEGORIES } from '@/lib/categories';
import { productListHref } from '@/lib/query';
import LogoutButton from './LogoutButton';
import SearchBox from './SearchBox';

/** 파랑 바탕 위 흰 테두리 버튼(로그인·회원가입·로그아웃) */
const OUTLINE = 'cursor-pointer rounded-sm border-[1.5px] border-white px-3 py-[7px] font-bold';

function Icon({ name }: { name: 'bag' | 'user' }) {
  // eslint-disable-next-line @next/next/no-img-element -- 피그마 아이콘(icon/bag, icon/user)
  return <img src={`/icons/${name}.svg`} alt="" width={20} height={20} />;
}

/** 피그마 Header(5:75). 윗줄은 로고·검색·계정, 아랫줄은 카테고리와 둘러보기. */
export default async function Header() {
  const member = await currentMember();
  return (
    <header className="bg-brand text-white">
      <div className="flex h-[100px] items-center gap-10 px-6">
        <Link href="/" className="font-display text-[34px] leading-none font-black tracking-[-1.02px]">
          FITORY
        </Link>
        <SearchBox />
        <div className="flex shrink-0 items-center gap-[22px] text-body">
          {member ? (
            <>
              {member.role === 'ADMIN' && <Link href="/admin/cancellations">관리자</Link>}
              <Link href="/cart" className="flex items-center gap-[5px]">
                <Icon name="bag" />
                장바구니
              </Link>
              <Link href="/mypage" className="flex items-center gap-[5px]">
                <Icon name="user" />
                마이페이지
              </Link>
              <LogoutButton className={OUTLINE} />
            </>
          ) : (
            <div className="flex items-center gap-3">
              <Link href="/login" className={OUTLINE}>
                로그인
              </Link>
              <Link href="/signup" className={OUTLINE}>
                회원가입
              </Link>
            </div>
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
