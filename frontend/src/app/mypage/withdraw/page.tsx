import { requireMember } from '@/lib/auth';
import { MyPageHeading, MyPageLayout } from '@/components/mypage/MyPageLayout';
import WithdrawForm from './WithdrawForm';

/** 피그마 Withdraw(40:9781). */
export default async function WithdrawPage() {
  await requireMember('/mypage/withdraw');
  return (
    <MyPageLayout active="withdraw">
      <MyPageHeading label="WITHDRAW" title="회원 탈퇴" />
      <div className="flex w-[640px] flex-col gap-5">
        <p className="border-t-2 border-brand p-6 text-body">탈퇴하면 이름, 연락처, 배송지가 삭제되며 되돌릴 수 없습니다.</p>
        <WithdrawForm />
      </div>
    </MyPageLayout>
  );
}
