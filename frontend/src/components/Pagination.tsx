import Link from 'next/link';
import { pageWindow } from '@/lib/query';

type Props = { page: number; totalPages: number; href: (page: number) => string };

const PAGE = 'flex h-9 min-w-9 items-center justify-center rounded-md px-3 text-small';

/** 피그마 Pagination(40:2986). 지금 페이지는 검은 바탕. */
export default function Pagination({ page, totalPages, href }: Props) {
  if (totalPages <= 1) {
    return null;
  }
  return (
    <nav aria-label="페이지" className="pagination flex justify-center gap-1.5 pt-6">
      {page > 1 && (
        <Link href={href(page - 1)} className={`${PAGE} text-muted`}>
          이전
        </Link>
      )}
      {pageWindow(page, totalPages).map((n) => (
        <Link
          key={n}
          href={href(n)}
          aria-current={n === page ? 'page' : undefined}
          className={`${PAGE} ${n === page ? 'bg-ink text-white' : 'text-muted'}`}
        >
          {n}
        </Link>
      ))}
      {page < totalPages && (
        <Link href={href(page + 1)} className={`${PAGE} text-muted`}>
          다음
        </Link>
      )}
    </nav>
  );
}
