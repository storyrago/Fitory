import { CATEGORIES } from '@/lib/categories';
import { Bone } from './Bone';

/** 피그마 Tab(5:38) 줄. 어느 탭이 고른 것인지는 주소마다 달라 모두 기본 모양으로 둔다. */
export function TabsSkeleton({ underline = false }: { underline?: boolean }) {
  return (
    <div className={`flex gap-7 ${underline ? 'border-b border-hairline' : ''}`}>
      {['전체', ...CATEGORIES.map((c) => c.name)].map((label) => (
        <span key={label} className="flex h-11 items-center border-b-2 border-transparent text-body">
          {label}
        </span>
      ))}
    </div>
  );
}

/** 피그마 Filter/Pill(5:31) 줄. 고른 정렬은 주소마다 달라 모두 기본 모양으로 둔다. */
export function PillsSkeleton({ labels }: { labels: string[] }) {
  return (
    <div className="flex gap-2">
      {labels.map((label) => (
        <span key={label} className="flex h-[30px] items-center rounded-full bg-surface px-3 text-caption text-muted">
          {label}
        </span>
      ))}
    </div>
  );
}

/** 글자가 카테고리마다 달라지는 알약 자리 */
export function PillBonesSkeleton({ widths }: { widths: string[] }) {
  return (
    <div className="flex gap-2">
      {widths.map((w, i) => (
        <Bone key={i} className={`h-[30px] rounded-full ${w}`} />
      ))}
    </div>
  );
}

export const SORT_LABELS = ['최신순', '낮은 가격순', '높은 가격순', '할인율순', '판매량순', '별점순', '찜 많은순'];
