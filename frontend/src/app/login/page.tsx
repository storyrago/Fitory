import { safeRedirect } from '@/lib/redirect';
import LoginForm from './LoginForm';

/** 피그마 Login(40:3003). */
export default async function LoginPage({ searchParams }: { searchParams: Promise<{ redirect?: string }> }) {
  const { redirect } = await searchParams;
  return (
    <main className="mx-auto flex w-[440px] flex-col gap-6 pt-14 pb-20">
      <div className="flex flex-col gap-2">
        <p aria-hidden="true" className="font-display text-[40px] leading-normal font-black text-brand">
          LOGIN
        </p>
        <h1 className="text-display font-bold">로그인</h1>
      </div>
      <LoginForm redirectTo={safeRedirect(redirect)} />
    </main>
  );
}
