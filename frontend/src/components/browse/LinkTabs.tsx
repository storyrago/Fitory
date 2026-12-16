import Link from 'next/link';

export type LinkItem = { href: string; label: string; active: boolean };

type Props = {
  label: string;
  items: LinkItem[];
  /** 검색 결과처럼 탭 아래 전체 폭에 옅은 선을 긋는다 */
  underline?: boolean;
};

/** 피그마 Tab(5:38). 고른 탭은 파란 글자에 밑줄. */
export default function LinkTabs({ label, items, underline }: Props) {
  return (
    <nav aria-label={label} className={['flex gap-7', underline && 'border-b border-hairline'].filter(Boolean).join(' ')}>
      {items.map((t) => (
        <Link
          key={t.href}
          href={t.href}
          scroll={false}
          aria-current={t.active ? 'true' : undefined}
          className={[
            'flex h-11 items-center border-b-2 text-body',
            t.active ? 'border-brand font-bold text-brand' : 'border-transparent text-ink',
          ].join(' ')}
        >
          {t.label}
        </Link>
      ))}
    </nav>
  );
}
