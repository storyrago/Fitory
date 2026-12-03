import Link from 'next/link';
import { requireAdmin } from '@/lib/auth';
import { ADMIN_TABS, cancellationStatusText, reasonText } from '@/lib/cancel';
import { won } from '@/lib/format';
import { orderApi } from '@/lib/server-api';
import type { AdminCancellationPage, CancellationStatus } from '@/lib/types';
import DecisionButtons from './DecisionButtons';

export default async function AdminCancellationsPage({
  searchParams,
}: {
  searchParams: Promise<{ status?: string; page?: string }>;
}) {
  const { status: statusValue, page: pageValue } = await searchParams;
  const status: CancellationStatus =
    ADMIN_TABS.find((t) => t.status === statusValue)?.status ?? 'REQUESTED';
  const page = /^\d{1,6}$/.test(pageValue ?? '') && Number(pageValue) >= 1 ? Number(pageValue) : 1;
  await requireAdmin(`/admin/cancellations?status=${status}&page=${page}`);
  const result = await orderApi<AdminCancellationPage>(`/api/admin/cancellations?status=${status}&page=${page}`);
  return (
    <main>
      <h1>취소 관리</h1>
      <nav className="chips" aria-label="취소 상태">
        {ADMIN_TABS.map((t) => (
          <Link key={t.status} href={`/admin/cancellations?status=${t.status}`} aria-current={t.status === status}>
            {t.label}
          </Link>
        ))}
      </nav>
      {result.items.length === 0 && <p>취소 신청이 없습니다.</p>}
      <ul className="address-list" aria-label="취소 신청">
        {result.items.map((c) => (
          <li key={c.id}>
            <strong>{cancellationStatusText(c.status)}</strong> / 취소 {c.id} / 주문 {c.orderId} / 회원 {c.memberId} /{' '}
            {new Date(c.requestedAt).toLocaleString('ko-KR')}
            <ul>
              {c.lines.map((l) => (
                <li key={l.orderLineId}>
                  {l.productName} / {l.sizeLabel} / {won(l.unitPrice)} × {l.quantity}
                </li>
              ))}
            </ul>
            <p>
              사유: {reasonText(c.reasonCode)}
              {c.reasonDetail && ` (${c.reasonDetail})`}
            </p>
            <p>
              환불액 {won(c.refundAmount)}
              {c.shippingFeeDeducted && ' (배송비 3,000원 차감)'}
            </p>
            {c.rejectReason && <p>거절 사유: {c.rejectReason}</p>}
            {c.status === 'REQUESTED' && <DecisionButtons id={c.id} />}
          </li>
        ))}
      </ul>
      {result.totalPages > 1 && (
        <nav className="pagination" aria-label="페이지">
          {Array.from({ length: result.totalPages }, (_, i) => i + 1).map((p) =>
            p === result.page ? (
              <strong key={p}>{p}</strong>
            ) : (
              <Link key={p} href={`/admin/cancellations?status=${status}&page=${p}`}>
                {p}
              </Link>
            ),
          )}
        </nav>
      )}
    </main>
  );
}
