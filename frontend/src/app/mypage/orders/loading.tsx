import { Bone } from '@/components/skeleton/Bone';
import { MyPageSkeleton } from '@/components/skeleton/MyPageSkeleton';
import { TitleSkeleton } from '@/components/skeleton/TitleSkeleton';

const ROWS = [
  ['w-[422px]', 'w-[130px]'],
  ['w-[332px]', 'w-[123px]'],
  ['w-[317px]', 'w-[130px]'],
];

// 피그마 My Orders · Loading(40:11685)
export default function Loading() {
  return (
    <MyPageSkeleton>
      <div className="flex flex-col gap-10">
        <TitleSkeleton label="ORDERS" title="주문내역" />
        <ul className="flex flex-col border-t border-ink">
          {ROWS.map(([a, b], i) => (
            <li key={i} className="flex flex-col gap-1.5 border-b border-hairline py-6">
              <Bone className={`h-[22px] ${a}`} />
              <Bone className={`h-5 ${b}`} />
            </li>
          ))}
        </ul>
      </div>
    </MyPageSkeleton>
  );
}
