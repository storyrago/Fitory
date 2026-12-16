import Link from 'next/link';
import type { LinkItem } from './LinkTabs';

/** 피그마 검색 결과 줄(7:286). 왼쪽 상품 수, 오른쪽 글자 정렬. */
export default function ResultBar({ count, sorts }: { count: number; sorts: LinkItem[] }) {
  return (
    <div className="flex items-center justify-between pt-7 pb-3">
      <p className="text-small text-muted">상품 {count.toLocaleString('ko-KR')}개</p>
      <nav aria-label="정렬" className="flex items-baseline gap-4">
        {sorts.map((s) => (
          <Link
            key={s.href}
            href={s.href}
            scroll={false}
            aria-current={s.active ? 'true' : undefined}
            className={s.active ? 'text-small font-bold text-ink' : 'text-caption text-subtle'}
          >
            {s.label}
          </Link>
        ))}
      </nav>
    </div>
  );
}
