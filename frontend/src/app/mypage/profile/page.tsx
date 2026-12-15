import { requireMember } from '@/lib/auth';
import { MyPageHeading, MyPageLayout } from '@/components/mypage/MyPageLayout';
import ProfileForm from './ProfileForm';

/** 피그마 My Profile(40:9585). */
export default async function ProfilePage() {
  const member = await requireMember('/mypage/profile');
  return (
    <MyPageLayout active="profile">
      <MyPageHeading label="PROFILE" title="회원정보 수정" />
      <ProfileForm member={member} />
    </MyPageLayout>
  );
}
