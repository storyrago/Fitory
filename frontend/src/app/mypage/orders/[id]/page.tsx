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
    <main>
      <h1>주문 상세</h1>
      <p>
        주문 번호 {order.id} / {new Date(order.createdAt).toLocaleString('ko-KR')}
      </p>
      <p>
        <strong>{statusText(order.status)}</strong>
        {order.status === 'FAILED' && ` - ${failureMessage(order.failureReason)}`}
      </p>

      <h2>주문 상품</h2>
      <ul className="address-list" aria-label="주문 상품">
        {order.lines.map((l) => (
          <li key={l.orderLineId}>
            {l.brandName} {l.productName} / {l.sizeLabel} × {l.quantity}
            <p>
              {won(l.unitPrice)} × {l.quantity} = {won(l.lineAmount)}
            </p>
            {(l.cancelledQuantity > 0 || l.cancelRequestedQuantity > 0) && (
              <p>
                {l.cancelledQuantity > 0 && `취소 완료 ${l.cancelledQuantity}개 `}
                {l.cancelRequestedQuantity > 0 && `취소 신청 중 ${l.cancelRequestedQuantity}개`}
              </p>
            )}
          </li>
        ))}
      </ul>
      {order.cancellable && (
        <p>
          <Link href={`/mypage/orders/${order.id}/cancel`} className={buttonClass('outline')}>
            취소 신청
          </Link>
        </p>
      )}
      {order.status === 'CONFIRMED' && (
        <>
          <h2>후기</h2>
          <OrderReviews
            orderId={order.id}
            lines={order.lines.map((l) => ({
              orderLineId: l.orderLineId,
              label: `${l.brandName} ${l.productName} / ${l.sizeLabel}`,
            }))}
          />
        </>
      )}

      {order.cancellations.length > 0 && (
        <>
          <h2>취소 내역</h2>
          {hasProcessingCancellation(order.cancellations) && <CancellationWatcher orderId={order.id} />}
          <ul className="address-list" aria-label="취소 내역">
            {order.cancellations.map((c) => (
              <li key={c.id}>
                <strong>{cancellationStatusText(c.status)}</strong> / {new Date(c.requestedAt).toLocaleString('ko-KR')}
                <p>
                  {c.lines.map((l) => `${lineName(l.orderLineId)} × ${l.quantity}`).join(', ')}
                </p>
                <p>
                  사유: {reasonText(c.reasonCode)}
                  {c.reasonDetail && ` (${c.reasonDetail})`}
                </p>
                <p>환불 {c.status === 'COMPLETED' ? '금액' : '예정액'} {won(c.refundAmount)}</p>
                {c.shippingFeeDeducted && <p>{SHIPPING_DEDUCTED_NOTICE}</p>}
                {c.rejectReason && <p>거절 사유: {c.rejectReason}</p>}
                {c.status === 'REQUESTED' && <WithdrawButton orderId={order.id} cancellationId={c.id} />}
              </li>
            ))}
          </ul>
        </>
      )}

      <h2>결제 금액</h2>
      <dl>
        <dt>상품 금액</dt>
        <dd>{won(order.itemsAmount)}</dd>
        <dt>배송비</dt>
        <dd>{won(order.shippingFee)}</dd>
        <dt>결제 금액</dt>
        <dd>
          <strong>{won(order.totalAmount)}</strong>
        </dd>
      </dl>

      <h2>배송지</h2>
      <p>
        {order.recipient} / {order.phone}
      </p>
      <p>
        ({order.zipcode}) {order.address1} {order.address2}
      </p>
    </main>
  );
}
