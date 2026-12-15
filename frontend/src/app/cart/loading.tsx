import { Bone } from '@/components/skeleton/Bone';
import { LoadingMain } from '@/components/skeleton/LoadingMain';
import { TitleSkeleton } from '@/components/skeleton/TitleSkeleton';

// 피그마 04 Cart · Loading(29:2205)
export default function Loading() {
  return (
    <LoadingMain className="flex flex-col">
      <div className="pb-6">
        <TitleSkeleton label="CART" title="장바구니" />
      </div>
      <div className="flex flex-col items-end gap-8 pb-20">
        <ul className="flex w-full flex-col">
          {[0, 1, 2].map((i) => (
            <li key={i} className="flex items-center gap-4 border-b border-hairline py-6">
              <span className="block size-5 rounded-sm bg-surface" />
              <Bone className="h-4 w-[360px]" />
              <span className="flex-1" />
              <Bone className="h-[18px] w-20" />
              <Bone className="h-9 w-[150px]" />
            </li>
          ))}
        </ul>
        <span className="inline-flex h-14 w-[280px] items-center justify-center rounded-md bg-brand px-5 text-body font-bold text-white">
          선택 상품 주문하기
        </span>
      </div>
    </LoadingMain>
  );
}
