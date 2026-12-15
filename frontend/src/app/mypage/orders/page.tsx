import Link from 'next/link';
import { requireMember } from '@/lib/auth';
import { won } from '@/lib/format';
import { failureMessage, listStatusText } from '@/lib/order-status';
import { orderApi } from '@/lib/server-api';
import type { OrderPage } from '@/lib/types';
import { EmptyState } from '@/components/ui/EmptyState';
import { MyPageHeading, MyPageLayout } from '@/components/mypage/MyPageLayout';

export default async function OrdersPage({ searchParams }: { searchParams: Promise<{ page?: string }> }) {
  const { page: pageValue } = await searchParams;
  const page = /^\d{1,6}$/.test(pageValue ?? '') && Number(pageValue) >= 1 ? Number(pageValue) : 1;
  await requireMember(`/mypage/orders?page=${page}`);
  const result = await orderApi<OrderPage>(`/api/orders?page=${page}`);
  return (
    <MyPageLayout active="orders">
      <MyPageHeading label="ORDERS" title="주문내역" />
      {result.items.length === 0 ? (
        <EmptyState illustration="box" message="주문내역이 없습니다." />
      ) : (
        <ul className="border-t border-ink" aria-label="주문내역">
          {result.items.map((o) => (
            <li key={o.id} className="border-b border-hairline">
              <Link href={`/mypage/orders/${o.id}`} className="flex items-center gap-4 py-6">
                <span className="flex min-w-0 flex-1 flex-col gap-1.5">
                  <span className="font-bold">
                    {new Date(o.createdAt).toLocaleString('ko-KR')} / {o.firstProductName}
                    {o.lineCount > 1 && ` 외 ${o.lineCount - 1}건`}
                  </span>
                  <span className="text-small text-muted">
                    {won(o.totalAmount)} /{' '}
                    <strong className={o.status === 'CANCELLED' ? 'font-bold' : 'font-bold text-ink'}>
                      {listStatusText(o)}
                    </strong>
                    {o.status === 'FAILED' && ` (${failureMessage(o.failureReason)})`}
                  </span>
                </span>
                {/* eslint-disable-next-line @next/next/no-img-element -- 고정 크기 아이콘 */}
                <img src="/icons/chevron-right.svg" alt="" width={20} height={20} className="shrink-0" />
              </Link>
            </li>
          ))}
        </ul>
      )}
      {result.totalPages > 1 && (
        <nav className="flex justify-center gap-4 text-small" aria-label="페이지">
          {Array.from({ length: result.totalPages }, (_, i) => i + 1).map((p) =>
            p === result.page ? (
              <strong key={p} className="font-bold text-brand" aria-current="page">
                {p}
              </strong>
            ) : (
              <Link key={p} href={`/mypage/orders?page=${p}`} className="text-muted">
                {p}
              </Link>
            ),
          )}
        </nav>
      )}
    </MyPageLayout>
  );
}
