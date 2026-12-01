import { notFound } from 'next/navigation';
import { requireMember } from '@/lib/auth';
import { won } from '@/lib/format';
import { failureMessage, statusText } from '@/lib/order-status';
import { ApiError, orderApi } from '@/lib/server-api';
import type { OrderDetail } from '@/lib/types';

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
          <li key={l.variantId}>
            {l.brandName} {l.productName} / {l.sizeLabel} × {l.quantity}
            <p>
              {won(l.unitPrice)} × {l.quantity} = {won(l.lineAmount)}
            </p>
          </li>
        ))}
      </ul>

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
