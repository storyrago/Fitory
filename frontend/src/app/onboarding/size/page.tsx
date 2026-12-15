import Link from 'next/link';
import SizeProfileForm from '@/components/size/SizeProfileForm';
import { requireMember } from '@/lib/auth';
import { safeRedirect } from '@/lib/redirect';
import { loadSizeForm } from '@/lib/size-server';
import { buttonClass } from '@/components/ui/Button';

export default async function SizeOnboardingPage({
  searchParams,
}: {
  searchParams: Promise<{ next?: string | string[] }>;
}) {
  const { next } = await searchParams;
  const target = safeRedirect(typeof next === 'string' ? next : undefined);
  await requireMember(`/onboarding/size?next=${encodeURIComponent(target)}`);
  const form = await loadSizeForm();

  return (
    <main className="mx-auto flex w-[440px] flex-col gap-6 pt-14 pb-20">
      <div className="flex flex-col gap-2">
        <p aria-hidden="true" className="font-display text-[40px] leading-normal font-black text-brand">
          MY SIZE
        </p>
        <h1 className="text-display font-bold">평소 사이즈</h1>
      </div>
      <p className="text-body text-muted">
        평소 입는 사이즈를 알려 주시면 구매 기록이 없어도 상품 상세에서 사이즈를 추천합니다. 마이페이지에서 언제든
        바꿀 수 있습니다.
      </p>
      {form ? (
        <SizeProfileForm options={form.options} initial={form.profile} next={target} />
      ) : (
        <>
          <p className="text-caption text-danger" role="alert">
            사이즈 정보를 불러오지 못했습니다. 마이페이지의 사이즈 관리에서 나중에 입력할 수 있습니다.
          </p>
          <Link href={target} className={buttonClass('outline', 'w-full')}>
            건너뛰기
          </Link>
        </>
      )}
    </main>
  );
}
