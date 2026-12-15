import type { ReactNode } from 'react';

type Props = {
  /** 영문 라벨. 예: CHECKOUT */
  label: string;
  title: string;
  /** hero: 큰 영문 라벨(주문서·주문 처리·주문 상세·취소 신청), section: SectionHeader와 같은 작은 라벨(장바구니·주문내역) */
  size?: 'hero' | 'section';
  /** 제목 아래 줄. 예: 주문 번호 */
  children?: ReactNode;
};

/** 화면 제목. 피그마의 Heading(40:7362 등)과 SectionHeader(40:1300) 모양을 h1으로 그린다. */
export function PageHeading({ label, title, size = 'section', children }: Props) {
  return (
    <div className={['flex flex-col', size === 'hero' ? 'gap-2' : 'gap-1.5'].join(' ')}>
      <p
        className={
          size === 'hero'
            ? 'font-display text-[40px] font-black text-brand'
            : 'font-display text-[13px] font-bold text-brand'
        }
      >
        {label}
      </p>
      <h1 className="text-display font-bold">{title}</h1>
      {children}
    </div>
  );
}
