import Link from 'next/link';
import GarmentChecklist from '@/components/size/GarmentChecklist';
import SizeProfileForm from '@/components/size/SizeProfileForm';
import { MyPageHeading, MyPageLayout } from '@/components/mypage/MyPageLayout';
import { RulerDivider } from '@/components/ui/RulerDivider';
import { requireMember } from '@/lib/auth';
import { categoryLabel } from '@/lib/size';
import { loadSizeForm } from '@/lib/size-server';
import type { CategoryCode } from '@/lib/types';

const CATEGORIES: CategoryCode[] = ['TOP', 'OUTER', 'BOTTOM'];

/** 피그마 My Size(40:8037). */
export default async function SizeManagePage() {
  await requireMember('/mypage/size');
  const form = await loadSizeForm();

  return (
    <MyPageLayout active="size">
      <MyPageHeading label="MY SIZE" title="사이즈 관리" />

      <section className="flex flex-col gap-5" aria-labelledby="usual-size-heading">
        <h2 id="usual-size-heading" className="text-title font-bold">
          평소 사이즈
        </h2>
        {form ? (
          <SizeProfileForm options={form.options} initial={form.profile} />
        ) : (
          <p className="text-caption text-danger" role="alert">
            평소 사이즈를 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.
          </p>
        )}
      </section>

      <RulerDivider />

      <section className="flex flex-col gap-5" aria-labelledby="garments-heading">
        <h2 id="garments-heading" className="text-title font-bold">
          내 기준 옷
        </h2>
        <p className="text-small text-muted">
          구매한 옷은 모두 사이즈 추천에 쓰입니다. 지금 몸에 맞지 않는 옷은 체크를 해제하세요. 입어 보고 큼·잘 맞음·작음을
          표시하면 잘 맞는 옷은 더 믿고, 크거나 작은 옷은 덜 믿습니다. 같은 버튼을 다시 누르면 표시를 지웁니다. 모두
          취소된 옷은 목록에 나오지 않습니다.
        </p>
        {CATEGORIES.map((c) => (
          <div key={c} className="flex flex-col gap-2">
            <h3 className="text-body font-bold">{categoryLabel(c)}</h3>
            <GarmentChecklist category={c} fitFeedback />
          </div>
        ))}
      </section>

      <p>
        <Link href="/mypage" className="text-small underline">
          마이페이지로
        </Link>
      </p>
    </MyPageLayout>
  );
}
