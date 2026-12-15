import type { InputHTMLAttributes } from 'react';

type Props = Omit<InputHTMLAttributes<HTMLInputElement>, 'type'>;

/**
 * 피그마 Checkbox · On/Off. 진짜 체크박스를 그림 위에 투명하게 겹쳐 두어 클릭과 키보드, 라벨이 그대로 동작한다.
 * 라벨은 바깥 <label>로 감싸거나 id로 잇는다.
 */
export function Checkbox({ className, ...input }: Props) {
  return (
    <span className={['relative inline-flex size-5 shrink-0', className].filter(Boolean).join(' ')}>
      <input type="checkbox" className="peer absolute inset-0 z-10 m-0 cursor-pointer opacity-0 disabled:cursor-not-allowed"
             {...input} />
      {/* eslint-disable-next-line @next/next/no-img-element -- 고정 크기 SVG라 최적화가 필요 없다 */}
      <img src="/icons/checkbox-off.svg" alt="" width={20} height={20}
           className="rounded-sm peer-checked:hidden peer-focus-visible:outline-2 peer-focus-visible:outline-brand" />
      {/* eslint-disable-next-line @next/next/no-img-element -- 고정 크기 SVG라 최적화가 필요 없다 */}
      <img src="/icons/checkbox-on.svg" alt="" width={20} height={20}
           className="hidden rounded-sm peer-checked:block peer-focus-visible:outline-2 peer-focus-visible:outline-brand" />
    </span>
  );
}
