import { requireMember } from '@/lib/auth';
import { MyPageLayout } from '@/components/mypage/MyPageLayout';

/** 피그마 05 My Page(11:529). */
export default async function MyPage() {
  const member = await requireMember('/mypage');
  return (
    <MyPageLayout>
      <div className="flex flex-col gap-0.5 border-t-2 border-brand py-7">
        <p className="text-title font-bold">{member.name}님</p>
        <p className="text-small text-muted">{member.email}</p>
      </div>
    </MyPageLayout>
  );
}
