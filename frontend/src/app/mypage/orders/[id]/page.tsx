import Link from 'next/link';
import { notFound } from 'next/navigation';
import { requireMember } from '@/lib/auth';
import { cancellationStatusText, hasProcessingCancellation, reasonText, SHIPPING_DEDUCTED_NOTICE } from '@/lib/cancel';
import { won } from '@/lib/format';
import { failureMessage, statusText } from '@/lib/order-status';
import { ApiError, orderApi } from '@/lib/server-api';
import type { OrderDetail } from '@/lib/types';
import CancellationWatcher from './CancellationWatcher';
import OrderReviews from './OrderReviews';
import WithdrawButton from './WithdrawButton';
import { buttonClass } from '@/components/ui/Button';
import { RulerDivider } from '@/components/ui/RulerDivider';
import { SectionHeader } from '@/components/ui/SectionHeader';
import { AmountSummary } from '@/components/purchase/AmountSummary';
import { PageHeading } from '@/components/purchase/PageHeading';

export default async function OrderDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^\d{1,18}$/.test(id)) {
    notFound();
  }
  await requireMember(`/mypage/orders/${id}`);
  let order: OrderDetail;
  try {
    order = await orderApi<OrderDetail>(`/api/orders/${id}`);
  } catch (e) {
    if (e instanceof ApiError && e.status === 404) {
      notFound();
    }
    throw e;
  }
  const lineName = (orderLineId: number) => {
    const l = order.lines.find((line) => line.orderLineId === orderLineId);
    return l ? `${l.productName} / ${l.sizeLabel}` : '';
  };
  return (
    <div className="flex flex-col gap-10 pt-8 pb-20">
      <PageHeading size="hero" label="ORDER" title="주문 상세">
        <p className="text-small text-muted">
          주문 번호 {order.id} / {new Date(order.createdAt).toLocaleString('ko-KR')}
        </p>
        <p className="font-bold text-brand">
          <strong>{statusText(order.status)}</strong>
          {order.status === 'FAILED' && ` - ${failureMessage(order.failureReason)}`}
        </p>
      </PageHeading>

      <section className="flex flex-col gap-4">
        <SectionHeader label="ITEMS" title="주문 상품" />
        <ul className="border-t border-hairline" aria-label="주문 상품">
          {order.lines.map((l) => (
            <li key={l.orderLineId} className="flex flex-col gap-1 border-b border-hairline py-5">
              <p className="text-caption text-muted">{l.brandName}</p>
              <p>
                {l.productName} / {l.sizeLabel} × {l.quantity}
              </p>
              <p className="font-bold">
                {won(l.unitPrice)} × {l.quantity} = {won(l.lineAmount)}
              </p>
              {(l.cancelledQuantity > 0 || l.cancelRequestedQuantity > 0) && (
                <p className="text-small font-bold text-brand">
                  {l.cancelledQuantity > 0 && `취소 완료 ${l.cancelledQuantity}개 `}
                  {l.cancelRequestedQuantity > 0 && `취소 신청 중 ${l.cancelRequestedQuantity}개`}
                </p>
              )}
            </li>
          ))}
        </ul>
        {order.cancellable && (
          <p>
            <Link href={`/mypage/orders/${order.id}/cancel`} className={buttonClass('outline', 'w-[120px]')}>
              취소 신청
            </Link>
          </p>
        )}
      </section>

      {order.status === 'CONFIRMED' && (
        <section className="flex flex-col gap-4">
          <SectionHeader label="REVIEW" title="후기" />
          <OrderReviews
            orderId={order.id}
            lines={order.lines.map((l) => ({
              orderLineId: l.orderLineId,
              label: `${l.brandName} ${l.productName} / ${l.sizeLabel}`,
            }))}
          />
        </section>
      )}

      <RulerDivider />

      {order.cancellations.length > 0 && (
        <section className="flex flex-col gap-4">
          <SectionHeader label="CANCEL" title="취소 내역" />
          {hasProcessingCancellation(order.cancellations) && <CancellationWatcher orderId={order.id} />}
          <ul aria-label="취소 내역">
            {order.cancellations.map((c) => (
              <li key={c.id} className="flex flex-col items-start gap-1.5 border-t-2 border-brand py-5">
                <p>
                  <strong className="font-bold text-brand">{cancellationStatusText(c.status)}</strong>{' '}
                  <span className="text-small text-muted">/ {new Date(c.requestedAt).toLocaleString('ko-KR')}</span>
                </p>
                <p>{c.lines.map((l) => `${lineName(l.orderLineId)} × ${l.quantity}`).join(', ')}</p>
                <p className="text-small text-muted">
                  사유: {reasonText(c.reasonCode)}
                  {c.reasonDetail && ` (${c.reasonDetail})`}
                </p>
                <p className="font-bold">
                  환불 {c.status === 'COMPLETED' ? '금액' : '예정액'} {won(c.refundAmount)}
                </p>
                {c.shippingFeeDeducted && <p className="text-small text-muted">{SHIPPING_DEDUCTED_NOTICE}</p>}
                {c.rejectReason && <p className="text-small text-danger">거절 사유: {c.rejectReason}</p>}
                {c.status === 'REQUESTED' && <WithdrawButton orderId={order.id} cancellationId={c.id} />}
              </li>
            ))}
          </ul>
        </section>
      )}

      <div className="flex items-start gap-20">
        <section className="flex min-w-0 flex-1 flex-col gap-4">
          <SectionHeader label="PAYMENT" title="결제 금액" />
          <AmountSummary itemsAmount={order.itemsAmount} shippingFee={order.shippingFee} totalAmount={order.totalAmount} />
        </section>
        <section className="flex min-w-0 flex-1 flex-col gap-4">
          <SectionHeader label="ADDRESS" title="배송지" />
          <div className="flex flex-col gap-1.5 border-t-2 border-brand pt-5">
            <p className="font-bold">
              {order.recipient} / {order.phone}
            </p>
            <p>
              ({order.zipcode}) {order.address1} {order.address2}
            </p>
          </div>
        </section>
      </div>
    </div>
  );
}
