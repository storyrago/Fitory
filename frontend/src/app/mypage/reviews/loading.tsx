import { Bone } from '@/components/skeleton/Bone';
import { MyPageSkeleton } from '@/components/skeleton/MyPageSkeleton';
import { TitleSkeleton } from '@/components/skeleton/TitleSkeleton';

function Row({ title, product, photos, actions }: { title: string; product: string; photos?: boolean; actions: number }) {
  return (
    <li className="flex flex-col gap-3 border-b border-hairline py-7">
      <Bone className={`h-[22px] ${title}`} />
      <Bone className={`h-5 ${product}`} />
      <span className="flex items-center gap-2">
        <Bone className="h-4 w-24" />
        <Bone className="h-5 w-[9px]" />
      </span>
      <span className="flex items-center gap-2">
        <Bone className="h-5 w-[52px]" />
        <Bone className="h-5 w-2" />
        <Bone className="h-5 w-2" />
        <Bone className="h-5 w-[13px]" />
        <Bone className="h-[22px] w-[55px]" />
      </span>
      {photos && (
        <span className="flex gap-2">
          <Bone className="size-[72px] rounded-md" />
          <Bone className="size-[72px] rounded-md" />
        </span>
      )}
      <Bone className="h-[22px] w-full" />
      <span className="flex gap-2">
        {Array.from({ length: actions }, (_, i) => (
          <Bone key={i} className="h-[34px] w-[50px] rounded-md" />
        ))}
      </span>
    </li>
  );
}

// 피그마 My Reviews · Loading(40:11993)
export default function Loading() {
  return (
    <MyPageSkeleton>
      <div className="flex flex-col gap-10">
        <TitleSkeleton label="REVIEW" title="내 후기" />
        <ul className="flex flex-col border-t border-ink">
          <Row title="w-[236px]" product="w-28" actions={2} />
          <Row title="w-[206px]" product="w-[163px]" photos actions={2} />
          <Row title="w-48" product="w-[261px]" actions={1} />
        </ul>
      </div>
    </MyPageSkeleton>
  );
}
