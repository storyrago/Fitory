import { requireMember } from '@/lib/auth';
import WithdrawForm from './WithdrawForm';

export default async function WithdrawPage() {
  await requireMember('/mypage/withdraw');
  return (
    <main className="form">
      <h1>회원 탈퇴</h1>
      <p>탈퇴하면 이름, 연락처, 배송지가 삭제되며 되돌릴 수 없습니다.</p>
      <WithdrawForm />
    </main>
  );
}
