import { won } from '@/lib/format';

type Props = { itemsAmount: number; shippingFee: number; totalAmount: number };

/** 피그마 Summary(40:7603). 파랑 윗선, 상품 금액·배송비, 라임 바탕의 결제 금액. */
export function AmountSummary({ itemsAmount, shippingFee, totalAmount }: Props) {
  return (
    <dl className="flex w-full flex-col border-t-2 border-brand pt-2">
      <div className="flex items-center justify-between py-3.5">
        <dt className="text-small text-muted">상품 금액</dt>
        <dd className="font-bold">{won(itemsAmount)}</dd>
      </div>
      <div className="flex items-center justify-between py-3.5">
        <dt className="text-small text-muted">배송비</dt>
        <dd className="font-bold">{won(shippingFee)}</dd>
      </div>
      <div className="flex items-center justify-between bg-lime px-4 py-3.5 font-bold">
        <dt>결제 금액</dt>
        <dd>
          <strong className="text-title text-brand">{won(totalAmount)}</strong>
        </dd>
      </div>
    </dl>
  );
}
