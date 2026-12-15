/* eslint-disable @next/next/no-img-element -- 피그마에서 받은 고정 크기 장식 SVG라 최적화가 필요 없다 */
import Link from 'next/link';
import { productListHref } from '@/lib/query';

const HEADLINE = "font-display text-[150px] leading-[0.88] font-black tracking-[-6px] whitespace-nowrap";
const TOOL_LABEL = 'absolute font-display font-bold whitespace-nowrap text-brand';
const TOOL_SHADOW = 'drop-shadow-[0px_18px_14px_#00084073]';

// 배지 둘레 글자. 27칸을 13.33°씩 돌려 놓는다(피그마 14:656)
const BADGE_TEXT = 'GET YOUR SIZE • FOR FREE • ';
const BADGE_STEP = 360 / BADGE_TEXT.length;

// 1440 밖으로 넓은 화면에서는 피그마 격자(64px, brand-line)를 같은 자리에 이어 그린다
const GRID_BEYOND = {
  backgroundImage:
    'linear-gradient(to right, var(--color-brand-line) 1px, transparent 1px), linear-gradient(to bottom, var(--color-brand-line) 1px, transparent 1px)',
  backgroundSize: '64px 64px',
  backgroundPosition: 'calc(50% - 720px) 0',
};

/** 피그마 홈 히어로(14:584). 파랑 바탕은 화면 끝까지, 그림 배치는 가운데 1440. 그림은 장식이라 읽지 않는다. */
export default function Hero() {
  return (
    <div className="bg-brand" style={GRID_BEYOND}>
    <section aria-labelledby="hero-title" className="relative mx-auto h-[800px] w-[1440px] overflow-hidden bg-brand text-white">
      <img src="/hero/grid.svg" alt="" width={1440.5} height={800.5} className="absolute top-0 left-0 max-w-none" />

      <h1 id="hero-title" className="absolute top-[90px] left-0 flex w-full flex-col items-center gap-7 text-center">
        <span className={HEADLINE}>
          <span className="text-lime">#</span>SIZE
        </span>
        <span className={HEADLINE}>BY WHAT</span>
        <span className={HEADLINE}>YOU BOUGHT</span>
      </h1>

      {/* 세모자 */}
      <div aria-hidden="true" className="absolute top-[40px] left-[54.36px] flex h-[286.068px] w-[307.919px] items-center justify-center">
        <div className="rotate-14">
          <img src="/hero/set-square.svg" alt="" width={260} height={230} className={`block max-w-none ${TOOL_SHADOW}`} />
        </div>
      </div>

      {/* 자 */}
      <div aria-hidden="true" className="absolute top-[230px] left-[879.05px] flex h-[210.875px] w-[501.579px] items-center justify-center">
        <div className={`relative h-[76px] w-[500px] rotate-16 ${TOOL_SHADOW}`}>
          <img src="/hero/ruler.svg" alt="" width={500} height={76} className="absolute top-0 left-0 block max-w-none" />
          <span className={`${TOOL_LABEL} top-[38px] left-[99px] text-[12px]`}>10</span>
          <span className={`${TOOL_LABEL} top-[38px] left-[191px] text-[12px]`}>20</span>
          <span className={`${TOOL_LABEL} top-[38px] left-[285px] text-[12px]`}>30</span>
          <span className={`${TOOL_LABEL} top-[38px] left-[379px] text-[12px]`}>40</span>
          <span className={`${TOOL_LABEL} top-[46px] left-[20px] text-[10px]`}>cm</span>
        </div>
      </div>

      {/* 줄자 */}
      <div aria-hidden="true" className="absolute top-[504.33px] left-[40px] flex h-[283.431px] w-[428.117px] items-center justify-center">
        <div className={`relative h-[230px] w-[400px] -rotate-8 ${TOOL_SHADOW}`}>
          <img src="/hero/tape-measure.svg" alt="" width={400} height={230} className="absolute top-0 left-0 block max-w-none" />
          <span className={`${TOOL_LABEL} top-[146px] left-[248px] text-[11px]`}>10</span>
          <span className={`${TOOL_LABEL} top-[146px] left-[326px] text-[11px]`}>20</span>
        </div>
      </div>

      <p className="absolute top-[620px] left-0 w-full text-center text-body font-bold">
        구매 기록이 곧 내 사이즈 기록. 산 옷의 실측으로 맞는 사이즈를 골라드려요
      </p>
      <div className="absolute top-[672px] left-0 flex w-full justify-center gap-3">
        <Link
          href="/onboarding/size"
          className="inline-flex h-14 items-center rounded-md bg-lime px-7 text-body font-bold text-brand"
        >
          평소 사이즈 입력하기
        </Link>
        <Link
          href={productListHref({ category: 'TOP' })}
          className="inline-flex h-14 items-center rounded-md border-[1.5px] border-white px-7 text-body font-bold text-white"
        >
          신상품 둘러보기
        </Link>
      </div>

      {/* GET YOUR SIZE 배지 */}
      <div aria-hidden="true" className="absolute top-[580px] left-[1140.5px] flex size-[225.351px] items-center justify-center">
        <div className="relative size-[190px] rotate-12">
          <img src="/hero/badge-ring.svg" alt="" width={190} height={190} className="absolute top-0 left-0 block max-w-none" />
          <img src="/hero/badge-center.png" alt="" width={110} height={110} className="absolute top-[40px] left-[40px] block max-w-none" />
          <img src="/hero/badge-arrow.svg" alt="" width={56} height={56} className="absolute top-[67px] left-[67px] block max-w-none" />
          {[...BADGE_TEXT].map((ch, i) =>
            ch === ' ' ? null : (
              <span
                key={i}
                className="absolute top-[11px] left-[87px] w-4 origin-[8px_84px] text-center font-display text-[13px] leading-4 font-bold text-brand"
                style={{ transform: `rotate(${i * BADGE_STEP}deg)` }}
              >
                {ch}
              </span>
            ),
          )}
        </div>
      </div>
    </section>
    </div>
  );
}
