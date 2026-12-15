import type { SelectHTMLAttributes } from 'react';

type Props = {
  /** sm: 높이 36(장바구니 수량), md: 높이 52(취소 수량·사유) */
  size?: 'sm' | 'md';
} & Omit<SelectHTMLAttributes<HTMLSelectElement>, 'size'>;

/** 피그마 Quantity select(46:8241)와 Select(40:10036) 모양의 기본 select. */
export function SelectBox({ size = 'md', className, ...select }: Props) {
  const sm = size === 'sm';
  return (
    <span className={['relative inline-flex', className].filter(Boolean).join(' ')}>
      <select
        className={[
          'w-full cursor-pointer appearance-none rounded-md border border-hairline bg-white text-body text-ink',
          'focus:border-brand focus:outline-none',
          sm ? 'h-9 pr-[34px] pl-3' : 'h-[52px] pr-11 pl-4',
        ].join(' ')}
        {...select}
      />
      {/* eslint-disable-next-line @next/next/no-img-element -- 고정 크기 아이콘 */}
      <img
        src={sm ? '/icons/chevron-down.svg' : '/icons/chevron-down-brand.svg'}
        alt=""
        width={sm ? 12 : 16}
        height={sm ? 12 : 16}
        className={['pointer-events-none absolute top-1/2 -translate-y-1/2', sm ? 'right-2.5' : 'right-4'].join(' ')}
      />
    </span>
  );
}
