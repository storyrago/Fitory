import { Bone } from '@/components/skeleton/Bone';
import { LoadingMain } from '@/components/skeleton/LoadingMain';
import { TitleSkeleton } from '@/components/skeleton/TitleSkeleton';
import { RulerDivider } from '@/components/ui/RulerDivider';

const ITEM_LINES = [
  ['w-[51px]', 'w-[228px]', 'w-[184px]'],
  ['w-[63px]', 'w-[189px]', 'w-[194px]', 'w-[79px]'],
];

// 피그마 Order Detail · Loading(40:11325)
export default function Loading() {
  return (
    <LoadingMain className="flex flex-col gap-10">
      <div className="flex flex-col gap-2.5">
        <p className="font-display text-[40px] font-black text-brand">ORDER</p>
        <p className="text-display font-bold">주문 상세</p>
        <Bone className="h-[11px] w-[260px]" />
        <Bone className="h-[13px] w-[63px]" />
      </div>

      <section className="flex flex-col gap-4">
        <TitleSkeleton label="ITEMS" title="주문 상품" />
        <ul className="flex flex-col border-y border-hairline">
          {ITEM_LINES.map((line, i) => (
            <li key={i} className={`flex flex-col gap-2.5 py-5 ${i > 0 ? 'border-t border-hairline' : ''}`}>
              {line.map((w, j) => (
                <Bone key={j} className={`${j === 0 ? 'h-2.5' : j === 3 ? 'h-[11px]' : 'h-[13px]'} ${w}`} />
              ))}
            </li>
          ))}
        </ul>
        <Bone className="h-[52px] w-[120px] rounded-md" />
      </section>

      <section className="flex flex-col gap-4">
        <TitleSkeleton label="REVIEW" title="후기" />
        <ul className="flex flex-col border-y border-hairline">
          {['w-[262px]', 'w-[237px]'].map((w, i) => (
            <li key={w} className={`flex items-center justify-between py-4 ${i > 0 ? 'border-t border-hairline' : ''}`}>
              <Bone className={`h-[13px] ${w}`} />
              <Bone className="h-[52px] w-[120px] rounded-md" />
            </li>
          ))}
        </ul>
      </section>

      <RulerDivider />

      <section className="flex flex-col gap-4">
        <TitleSkeleton label="CANCEL" title="취소 내역" />
        <div className="flex flex-col gap-2.5 border-t-2 border-brand py-5">
          <span className="flex gap-2">
            <Bone className="h-[13px] w-[63px]" />
            <Bone className="h-[11px] w-[179px]" />
          </span>
          <Bone className="h-[13px] w-[189px]" />
          <Bone className="h-[11px] w-[176px]" />
          <Bone className="h-[13px] w-[134px]" />
        </div>
      </section>

      <div className="flex items-start gap-20">
        <section className="flex min-w-0 flex-1 flex-col gap-4">
          <TitleSkeleton label="PAYMENT" title="결제 금액" />
          <dl className="flex flex-col border-t-2 border-brand pt-2">
            <div className="flex items-center justify-between py-3.5">
              <dt className="text-small text-muted">상품 금액</dt>
              <Bone className="h-[13px] w-[77px]" />
            </div>
            <div className="flex items-center justify-between py-3.5">
              <dt className="text-small text-muted">배송비</dt>
              <Bone className="h-[13px] w-[25px]" />
            </div>
            <div className="flex items-center justify-between px-4 py-3.5">
              <dt className="text-body font-bold">결제 금액</dt>
              <Bone className="h-4 w-[94px]" />
            </div>
          </dl>
        </section>
        <section className="flex min-w-0 flex-1 flex-col gap-4">
          <TitleSkeleton label="ADDRESS" title="배송지" />
          <div className="flex flex-col gap-2.5 border-t-2 border-brand pt-5">
            <Bone className="h-[13px] w-[174px]" />
            <Bone className="h-[13px] w-[300px]" />
          </div>
        </section>
      </div>
    </LoadingMain>
  );
}
