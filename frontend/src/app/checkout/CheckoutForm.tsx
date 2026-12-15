'use client';

import { useEffect, useState } from 'react';
import { redirectToLoginIfExpired, request } from '@/lib/client-api';
import { won } from '@/lib/format';
import type { Address, OrderItem, Quote } from '@/lib/types';
import { buttonClass } from '@/components/ui/Button';
import { RulerDivider } from '@/components/ui/RulerDivider';
import { SectionHeader } from '@/components/ui/SectionHeader';
import { AmountSummary } from '@/components/purchase/AmountSummary';
import { SoldOutBadge } from '@/components/purchase/StockBadge';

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
    return error ? (
      <p className="text-small text-danger">{error}</p>
    ) : (
      <p className="text-muted">주문서를 계산하는 중입니다.</p>
    );
  }

  return (
    <div className="flex items-start gap-20">
      <div className="flex w-[720px] shrink-0 flex-col gap-6">
        <SectionHeader label="ITEMS" title="주문 상품" />
        <ul className="border-t border-hairline" aria-label="주문 상품">
          {quote.lines.map((l) => (
            <li key={l.variantId} className="flex items-start justify-between gap-6 border-b border-hairline py-5">
              <div className="flex flex-col gap-1">
                <p className="text-caption text-muted">{l.brandName}</p>
                <p className="flex items-center gap-2">
                  {l.productName} / {l.sizeLabel} × {l.quantity}
                  {l.stockStatus === 'SOLD_OUT' && <SoldOutBadge />}
                </p>
              </div>
              <p className="shrink-0 font-bold">{won(l.lineAmount)}</p>
            </li>
          ))}
        </ul>
        <RulerDivider />
        <SectionHeader label="ADDRESS" title="배송지" />
        <div role="radiogroup" aria-label="배송지" className="flex flex-col">
          {addresses.map((a) => (
            <label key={a.id} className="flex cursor-pointer items-center gap-3 py-3.5 text-muted has-checked:text-ink">
              <span className="relative inline-flex size-5 shrink-0">
                <input
                  type="radio"
                  name="address"
                  className="peer absolute inset-0 m-0 cursor-pointer opacity-0"
                  checked={addressId === a.id}
                  onChange={() => setAddressId(a.id)}
                />
                {/* eslint-disable-next-line @next/next/no-img-element -- 고정 크기 아이콘 */}
                <img src="/icons/radio-off.svg" alt="" width={20} height={20} className="pointer-events-none peer-checked:hidden" />
                {/* eslint-disable-next-line @next/next/no-img-element -- 고정 크기 아이콘 */}
                <img
                  src="/icons/radio-on.svg"
                  alt=""
                  width={20}
                  height={20}
                  className="pointer-events-none hidden peer-checked:block"
                />
                <span className="pointer-events-none absolute -inset-1 rounded-full peer-focus-visible:outline-2 peer-focus-visible:outline-brand" />
              </span>
              {a.label} ({a.zipcode}) {a.address1} {a.address2}
            </label>
          ))}
        </div>
      </div>

      <div className="flex min-w-0 flex-1 flex-col gap-6">
        <SectionHeader label="PAYMENT" title="결제" />
        <p className="text-small font-bold">결제 수단: 가상 결제</p>
        <AmountSummary itemsAmount={quote.itemsAmount} shippingFee={quote.shippingFee} totalAmount={quote.totalAmount} />
        {notice && <p className="text-small font-bold text-brand">{notice}</p>}
        {error && <p className="text-small text-danger">{error}</p>}
        <button type="button" className={buttonClass('primary', 'h-14! w-full')} onClick={pay} disabled={submitting}>
          결제하기
        </button>
      </div>
    </div>
  );
}
