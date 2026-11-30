import { requireMember } from '@/lib/auth';
import ProfileForm from './ProfileForm';

export default async function ProfilePage() {
  const member = await requireMember('/mypage/profile');
  return (
    <main className="form">
      <h1>회원정보 수정</h1>
      <ProfileForm member={member} />
    </main>
  );
}
