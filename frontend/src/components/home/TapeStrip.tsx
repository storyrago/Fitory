/* eslint-disable @next/next/no-img-element -- 피그마에서 받은 고정 크기 장식 SVG */

// 숫자 자리(피그마 21:701~21:711의 x)
const MARKS = [140.5, 258.5, 378.5, 498, 618.5, 738, 859, 978, 1098, 1214.5, 1337];

/** 피그마 홈 줄자 띠(21:578). 라임 띠는 화면 끝까지, 눈금은 가운데 1440. 장식이라 읽지 않는다. */
export default function TapeStrip() {
  return (
    <div aria-hidden="true" className="bg-lime">
    <div className="relative mx-auto h-16 w-[1440px] font-display font-bold text-brand">
      <img src="/hero/ticks.svg" alt="" width={1440} height={64} className="absolute top-0 left-0 block max-w-none" />
      <span className="absolute top-[36px] left-[20px] text-[11px] leading-[normal]">cm</span>
      {MARKS.map((x, i) => (
        <span key={x} className="absolute top-[34px] text-[13px] leading-[normal]" style={{ left: x }}>
          {i + 1}
        </span>
      ))}
    </div>
    </div>
  );
}
