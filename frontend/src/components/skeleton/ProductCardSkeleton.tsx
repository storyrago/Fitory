import { Bone } from './Bone';

// 피그마 설명: Shimmer가 왼쪽→오른쪽으로 1.2초마다 지나간다
const SHIMMER = '@keyframes fitory-shimmer{from{background-position:-120px 0}to{background-position:calc(100% + 120px) 0}}';

/** 피그마 ProductCard/Skeleton(27:579). */
export function ProductCardSkeleton() {
  return (
    <li className="flex flex-col gap-2 pb-2.5">
      <style href="fitory-shimmer" precedence="default">
        {SHIMMER}
      </style>
      <span className="block aspect-[228/274] rounded-md bg-skeleton bg-[linear-gradient(90deg,#ffffff00,#ffffff99,#ffffff00)] bg-[length:120px_100%] bg-no-repeat [background-position:60px_0] animate-[fitory-shimmer_1.2s_linear_infinite] motion-reduce:animate-none" />
      <Bone className="mt-0.5 h-3.5 w-16" />
      <Bone className="h-3.5 w-[170px] max-w-full" />
      <Bone className="h-[18px] w-24" />
      <Bone className="h-2.5 w-20" />
    </li>
  );
}

/** ProductGrid와 같은 5열 격자. 마이페이지 찜 목록은 4열(cols=4)이다. */
export function ProductGridSkeleton({ count, cols = 5 }: { count: number; cols?: 4 | 5 }) {
  const grid = cols === 4 ? 'grid-cols-4 gap-x-5' : 'grid-cols-5 gap-x-[15px]';
  return (
    <ul className={`grid gap-y-10 ${grid}`}>
      {Array.from({ length: count }, (_, i) => (
        <ProductCardSkeleton key={i} />
      ))}
    </ul>
  );
}
