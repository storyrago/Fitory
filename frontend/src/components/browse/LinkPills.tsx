import Link from 'next/link';
import type { LinkItem } from './LinkTabs';

/** 피그마 Filter/Pill(5:31). 고른 것은 검은 바탕. */
export default function LinkPills({ label, items }: { label: string; items: LinkItem[] }) {
  return (
    <nav aria-label={label} className="flex flex-wrap gap-2">
      {items.map((p) => (
        <Link
          key={p.href}
          href={p.href}
          scroll={false}
          aria-current={p.active ? 'true' : undefined}
          className={[
            'flex h-[30px] items-center rounded-full px-3 text-caption',
            p.active ? 'bg-ink text-white' : 'bg-surface text-muted',
          ].join(' ')}
        >
          {p.label}
        </Link>
      ))}
    </nav>
  );
}
