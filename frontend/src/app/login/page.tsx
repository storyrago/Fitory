import { safeRedirect } from '@/lib/redirect';
import LoginForm from './LoginForm';

export default async function LoginPage({ searchParams }: { searchParams: Promise<{ redirect?: string }> }) {
  const { redirect } = await searchParams;
  return (
    <main className="form">
      <h1>로그인</h1>
      <LoginForm redirectTo={safeRedirect(redirect)} />
    </main>
  );
}
