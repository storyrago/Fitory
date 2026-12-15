import { Bone } from '@/components/skeleton/Bone';
import { SORT_LABELS, TabsSkeleton } from '@/components/skeleton/Chrome';
import { LoadingMain } from '@/components/skeleton/LoadingMain';
import { ProductGridSkeleton } from '@/components/skeleton/ProductCardSkeleton';
import { TitleSkeleton } from '@/components/skeleton/TitleSkeleton';

// 피그마 02 Shop · Loading(29:1463). 제목과 고른 탭·정렬은 주소마다 달라 막대·기본 모양으로 둔다
export default function Loading() {
  return (
    <LoadingMain className="flex flex-col">
      <TitleSkeleton />
      <div className="pt-4">
        <TabsSkeleton underline />
      </div>
      <div className="flex items-center justify-between pt-7 pb-3">
        <span className="flex gap-1">
          <Bone className="h-3 w-[26px]" />
          <Bone className="h-3 w-[38px]" />
        </span>
        <span className="flex gap-4 text-caption text-subtle">
          {['관련도순', ...SORT_LABELS].map((s) => (
            <span key={s}>{s}</span>
          ))}
        </span>
      </div>
      <div className="pt-2">
        <ProductGridSkeleton count={15} />
      </div>
    </LoadingMain>
  );
}
