import Link from 'next/link';
import { pageWindow } from '@/lib/query';

type Props = { page: number; totalPages: number; href: (page: number) => string };

export default function Pagination({ page, totalPages, href }: Props) {
  if (totalPages <= 1) {
    return null;
  }
  return (
    <nav aria-label="페이지" className="pagination">
      {page > 1 && <Link href={href(page - 1)}>이전</Link>}
      {pageWindow(page, totalPages).map((n) => (
        <Link key={n} href={href(n)} aria-current={n === page ? 'page' : undefined}>
          {n}
        </Link>
      ))}
      {page < totalPages && <Link href={href(page + 1)}>다음</Link>}
    </nav>
  );
}
