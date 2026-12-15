import Link from 'next/link';
import { requireMember } from '@/lib/auth';

export default async function MyPage() {
  const member = await requireMember('/mypage');
  return (
    <main>
      <h1>마이페이지</h1>
      <p>
        <strong>{member.name}님</strong>
      </p>
      <p>{member.email}</p>
      <ul className="menu">
        <li>
          <Link href="/mypage/orders">주문내역</Link>
        </li>
        <li>
          <Link href="/mypage/reviews">내 후기</Link>
        </li>
        <li>
          <Link href="/mypage/wishes">찜 목록</Link>
        </li>
        <li>
          <Link href="/mypage/size">사이즈 관리</Link>
        </li>
        <li>
          <Link href="/mypage/profile">회원정보 수정</Link>
        </li>
        <li>
          <Link href="/mypage/addresses">배송지 관리</Link>
        </li>
        <li>
          <Link href="/mypage/withdraw">회원 탈퇴</Link>
        </li>
      </ul>
    </main>
  );
}
