import { Bone } from '@/components/skeleton/Bone';
import { PillsSkeleton, SORT_LABELS, TabsSkeleton } from '@/components/skeleton/Chrome';
import { LoadingMain } from '@/components/skeleton/LoadingMain';
import { ProductGridSkeleton } from '@/components/skeleton/ProductCardSkeleton';
import { TitleSkeleton } from '@/components/skeleton/TitleSkeleton';
import { buttonClass } from '@/components/ui/Button';

// 피그마 Brand · Loading(40:7008). 브랜드 이름은 데이터라 막대로 둔다
export default function Loading() {
  return (
    <LoadingMain className="flex flex-col gap-6">
      <TitleSkeleton label="BRAND" />
      <div className="flex flex-col gap-4">
        <TabsSkeleton />
        <div className="flex items-center gap-2">
          <span className="block h-[52px] w-[360px] rounded-md border border-hairline" />
          <span className={buttonClass('primary', 'w-60')}>검색</span>
        </div>
        <PillsSkeleton labels={SORT_LABELS} />
      </div>
      <div className="flex flex-col gap-4">
        <Bone className="h-4 w-[58px]" />
        <ProductGridSkeleton count={10} />
      </div>
    </LoadingMain>
  );
}
