import { Bone } from '@/components/skeleton/Bone';
import { MyPageSkeleton } from '@/components/skeleton/MyPageSkeleton';
import { ProductGridSkeleton } from '@/components/skeleton/ProductCardSkeleton';
import { TitleSkeleton } from '@/components/skeleton/TitleSkeleton';

// 피그마 My Wishes · Loading(40:11798)
export default function Loading() {
  return (
    <MyPageSkeleton>
      <div className="flex flex-col gap-10">
        <TitleSkeleton label="WISH" title="찜 목록" />
        <Bone className="h-5 w-[79px]" />
        <ProductGridSkeleton count={8} cols={4} />
      </div>
    </MyPageSkeleton>
  );
}
