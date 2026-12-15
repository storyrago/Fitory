import { PillBonesSkeleton, TabsSkeleton } from '@/components/skeleton/Chrome';
import { LoadingMain } from '@/components/skeleton/LoadingMain';
import { ProductGridSkeleton } from '@/components/skeleton/ProductCardSkeleton';
import { TitleSkeleton } from '@/components/skeleton/TitleSkeleton';

// 피그마 Best · Loading(40:5990). 세부 종류 알약은 카테고리마다 글자가 달라 막대로 둔다
export default function Loading() {
  return (
    <LoadingMain className="flex flex-col gap-6">
      <TitleSkeleton label="BEST" title="베스트" subtitle="최근 30일 동안 많이 팔린 상품이에요." />
      <div className="flex flex-col gap-4">
        <TabsSkeleton />
        <PillBonesSkeleton widths={['w-11', 'w-14', 'w-14', 'w-11', 'w-14', 'w-11', 'w-11']} />
      </div>
      <ProductGridSkeleton count={10} />
    </LoadingMain>
  );
}
