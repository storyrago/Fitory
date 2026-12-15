import { Bone } from '@/components/skeleton/Bone';
import { LoadingMain } from '@/components/skeleton/LoadingMain';
import { ProductGridSkeleton } from '@/components/skeleton/ProductCardSkeleton';
import { TitleSkeleton } from '@/components/skeleton/TitleSkeleton';
import { RulerDivider } from '@/components/ui/RulerDivider';
import { CATEGORIES } from '@/lib/categories';

// 피그마 Picks · Loading(40:6291). 섹션 제목("상의에서 많이 찾는 니트")은 데이터라 막대로 둔다.
// 부제도 막대로 둔다: e2e가 부제가 보인 뒤 개인화 문구가 없는지 확인하므로, 뼈대에 부제가 있으면 확인이 너무 일찍 끝난다
export default function Loading() {
  return (
    <LoadingMain className="flex flex-col gap-12">
      <div className="flex flex-col gap-3">
        <TitleSkeleton label="PICKS" title="이건 어때요?" />
        <Bone className="h-3.5 w-[380px]" />
        <Bone className="h-4 w-[274px]" />
      </div>
      {CATEGORIES.map((c, i) => (
        <div key={c.code} className="flex flex-col gap-12">
          {i > 0 && <RulerDivider />}
          <section className="flex flex-col gap-6">
            <TitleSkeleton label={c.code} />
            <ProductGridSkeleton count={i === CATEGORIES.length - 1 ? 4 : 5} />
          </section>
        </div>
      ))}
    </LoadingMain>
  );
}
