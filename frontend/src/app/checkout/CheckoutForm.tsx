'use client';

import { useEffect, useState } from 'react';
import { redirectToLoginIfExpired, request } from '@/lib/client-api';
import { won } from '@/lib/format';
import type { Address, OrderItem, Quote } from '@/lib/types';
import { buttonClass } from '@/components/ui/Button';

export default function CheckoutForm({
  items,
  fromCart,
  addresses,
}: {
  items: OrderItem[];
  fromCart: boolean;
  addresses: Address[];
}) {
  // 결제하기를 여러 번 눌러도 주문은 하나다. 서버는 같은 요청 번호의 주문이 있으면 그 번호를 돌려준다
  const [requestId] = useState(() => crypto.randomUUID());
  const [quote, setQuote] = useState<Quote | null>(null);
  const [addressId, setAddressId] = useState(() => (addresses.find((a) => a.defaultAddress) ?? addresses[0]).id);
  const [notice, setNotice] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    request<Quote>('POST', '/api/orders/preview', { items }).then((result) => {
      if (redirectToLoginIfExpired(result)) {
        return;
      }
      if (result.ok) {
        setQuote(result.data);
      } else {
        setError(result.error.message);
      }
    });
  }, [items]);

  async function pay() {
    if (!quote) {
      return;
    }
    setSubmitting(true);
    const result = await request<{ orderId: number }>('POST', '/api/orders', {
      requestId,
      items,
      addressId,
      expectedTotalAmount: quote.totalAmount,
      fromCart,
    });
    if (redirectToLoginIfExpired(result)) {
      return;
    }
    if (result.ok) {
      window.location.href = `/orders/${result.data.orderId}/processing`;
      return;
    }
    setSubmitting(false);
    if (result.error.code === 'PRICE_CHANGED' && result.error.detail) {
      setQuote(result.error.detail as Quote);
      setNotice('가격이 바뀌었습니다. 바뀐 금액을 확인하고 다시 결제해 주세요.');
      return;
    }
    setError(result.error.message);
  }

  if (!quote) {
    return error ? <p className="field-error">{error}</p> : <p>주문서를 계산하는 중입니다.</p>;
  }

  return (
    <div className="form">
      <h2>주문 상품</h2>
      <ul className="address-list" aria-label="주문 상품">
        {quote.lines.map((l) => (
          <li key={l.variantId}>
            {l.brandName} {l.productName} / {l.sizeLabel} × {l.quantity}
            {l.stockStatus === 'SOLD_OUT' && <span className="tag">품절</span>}
            <p>{won(l.lineAmount)}</p>
          </li>
        ))}
      </ul>

      <h2>배송지</h2>
      <div role="radiogroup" aria-label="배송지">
        {addresses.map((a) => (
          <label key={a.id}>
            <input type="radio" name="address" checked={addressId === a.id} onChange={() => setAddressId(a.id)} />
            {a.label} ({a.zipcode}) {a.address1} {a.address2}
          </label>
        ))}
      </div>

      <h2>결제</h2>
      <p>결제 수단: 가상 결제</p>
      <dl>
        <dt>상품 금액</dt>
        <dd>{won(quote.itemsAmount)}</dd>
        <dt>배송비</dt>
        <dd>{won(quote.shippingFee)}</dd>
        <dt>결제 금액</dt>
        <dd>
          <strong>{won(quote.totalAmount)}</strong>
        </dd>
      </dl>

      {notice && <p className="notice">{notice}</p>}
      {error && <p className="field-error">{error}</p>}
      <button type="button" className={buttonClass('primary')} onClick={pay} disabled={submitting}>
        결제하기
      </button>
    </div>
  );
}
