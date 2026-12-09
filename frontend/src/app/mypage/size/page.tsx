import Link from 'next/link';
import GarmentChecklist from '@/components/size/GarmentChecklist';
import SizeProfileForm from '@/components/size/SizeProfileForm';
import { requireMember } from '@/lib/auth';
import { categoryLabel } from '@/lib/size';
import { loadSizeForm } from '@/lib/size-server';
import type { CategoryCode } from '@/lib/types';

const CATEGORIES: CategoryCode[] = ['TOP', 'OUTER', 'BOTTOM'];

export default async function SizeManagePage() {
  await requireMember('/mypage/size');
  const form = await loadSizeForm();

  return (
    <main>
      <h1>사이즈 관리</h1>

      <section className="form" aria-labelledby="usual-size-heading">
        <h2 id="usual-size-heading">평소 사이즈</h2>
        {form ? (
          <SizeProfileForm options={form.options} initial={form.profile} />
        ) : (
          <p className="form-error" role="alert">
            평소 사이즈를 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.
          </p>
        )}
      </section>

      <section aria-labelledby="garments-heading">
        <h2 id="garments-heading">내 기준 옷</h2>
        <p className="muted">
          구매한 옷은 모두 사이즈 추천에 쓰입니다. 지금 몸에 맞지 않는 옷은 체크를 해제하세요. 입어 보고 큼·잘 맞음·작음을
          표시하면 잘 맞는 옷은 더 믿고, 크거나 작은 옷은 덜 믿습니다. 같은 버튼을 다시 누르면 표시를 지웁니다. 모두
          취소된 옷은 목록에 나오지 않습니다.
        </p>
        {CATEGORIES.map((c) => (
          <div key={c}>
            <h3>{categoryLabel(c)}</h3>
            <GarmentChecklist category={c} fitFeedback />
          </div>
        ))}
      </section>

      <p>
        <Link href="/mypage">마이페이지로</Link>
      </p>
    </main>
  );
}
