import Link from 'next/link';
import { requireMember } from '@/lib/auth';
import { won } from '@/lib/format';
import { failureMessage, listStatusText } from '@/lib/order-status';
import { orderApi } from '@/lib/server-api';
import type { OrderPage } from '@/lib/types';

export default async function OrdersPage({ searchParams }: { searchParams: Promise<{ page?: string }> }) {
  const { page: pageValue } = await searchParams;
  const page = /^\d{1,6}$/.test(pageValue ?? '') && Number(pageValue) >= 1 ? Number(pageValue) : 1;
  await requireMember(`/mypage/orders?page=${page}`);
  const result = await orderApi<OrderPage>(`/api/orders?page=${page}`);
  return (
    <main>
      <h1>주문내역</h1>
      {result.items.length === 0 && <p>주문내역이 없습니다.</p>}
      <ul className="address-list" aria-label="주문내역">
        {result.items.map((o) => (
          <li key={o.id}>
            <Link href={`/mypage/orders/${o.id}`}>
              {new Date(o.createdAt).toLocaleString('ko-KR')} / {o.firstProductName}
              {o.lineCount > 1 && ` 외 ${o.lineCount - 1}건`}
            </Link>
            <p>
              {won(o.totalAmount)} / {listStatusText(o)}
              {o.status === 'FAILED' && ` (${failureMessage(o.failureReason)})`}
            </p>
          </li>
        ))}
      </ul>
      {result.totalPages > 1 && (
        <nav className="pagination" aria-label="페이지">
          {Array.from({ length: result.totalPages }, (_, i) => i + 1).map((p) =>
            p === result.page ? (
              <strong key={p}>{p}</strong>
            ) : (
              <Link key={p} href={`/mypage/orders?page=${p}`}>
                {p}
              </Link>
            ),
          )}
        </nav>
      )}
    </main>
  );
}
