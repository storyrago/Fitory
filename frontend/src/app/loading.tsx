'use client';

import { Fragment } from 'react';
import { usePathname } from 'next/navigation';
import { Bone } from '@/components/skeleton/Bone';
import { LoadingMain } from '@/components/skeleton/LoadingMain';
import { ProductGridSkeleton } from '@/components/skeleton/ProductCardSkeleton';
import { TitleSkeleton } from '@/components/skeleton/TitleSkeleton';
import { RulerDivider } from '@/components/ui/RulerDivider';
import { CATEGORIES } from '@/lib/categories';

// 맨 위 loading은 자기 loading이 없는 모든 화면(로그인, 주문서 등)도 감싼다.
// 홈 뼈대(피그마 01 Home · Loading, 27:587)는 홈에서만 보이고, 나머지 화면은 막대 몇 개만 보인다
export default function Loading() {
  const pathname = usePathname();
  if (pathname !== '/') {
    return (
      <LoadingMain className="flex flex-col gap-4">
        <Bone className="h-3 w-14" />
        <Bone className="h-7 w-[220px]" />
      </LoadingMain>
    );
  }
  return (
    <LoadingMain className="flex flex-col gap-14">
      {CATEGORIES.map((c, i) => (
        <Fragment key={c.code}>
          {i > 0 && <RulerDivider className="-mx-[120px] w-[1440px]" />}
          <section className="flex flex-col gap-5">
            <TitleSkeleton label={c.code} title={`${c.name} 신상품`} more="더 보기" />
            <ProductGridSkeleton count={5} />
          </section>
        </Fragment>
      ))}
    </LoadingMain>
  );
}
