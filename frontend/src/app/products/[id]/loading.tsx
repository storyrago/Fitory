import { Bone } from '@/components/skeleton/Bone';
import { LoadingMain } from '@/components/skeleton/LoadingMain';
import { TitleSkeleton } from '@/components/skeleton/TitleSkeleton';
import { RulerDivider } from '@/components/ui/RulerDivider';

const FULL_RULER = '-mx-[120px] w-[1440px]';
// 실측표: 첫 줄은 머리글, 나머지는 사이즈별 값 자리
const TABLE_FIRST_COL = ['w-[39px]', 'w-[9px]', 'w-[45px]', 'w-[9px]', 'w-[17px]', 'w-[26px]'];
const TABLE_HEAD = ['w-[26px]', 'w-[52px]', 'w-[52px]', 'w-[52px]'];

function Info() {
  return (
    <div className="flex min-w-0 flex-1 flex-col pl-10">
      <div className="flex flex-col gap-1.5 pb-5">
        <Bone className="h-3.5 w-[63px]" />
        <Bone className="h-[17px] w-52" />
        <Bone className="h-[11px] w-[149px]" />
      </div>
      <div className="flex flex-col gap-1 pb-5">
        <Bone className="h-[11px] w-9" />
        <span className="flex items-end gap-2">
          <Bone className="h-[22px] w-14" />
          <Bone className="h-6 w-[116px]" />
          <Bone className="h-3 w-14" />
        </span>
      </div>
      <div className="flex flex-col gap-3 border-t border-hairline py-5">
        <p className="text-small font-bold">사이즈별 재고</p>
        <span className="flex gap-2">
          {[0, 1, 2, 3, 4].map((i) => (
            <Bone key={i} className="h-[60px] w-[98px] rounded-full" />
          ))}
        </span>
      </div>
      <div className="flex flex-col gap-3 rounded-2xl bg-surface px-6 py-[22px]">
        <span className="flex items-center justify-between">
          <Bone className="h-3 w-[68px]" />
          <Bone className="h-[11px] w-[78px]" />
        </span>
        <span className="flex w-fit rounded-full bg-surface px-[18px] py-1.5">
          <Bone className="h-[22px] w-[76px]" />
        </span>
        <Bone className="h-3 w-[260px]" />
        <span className="flex flex-col gap-2 pt-1.5">
          {[
            ['w-12', 'w-[154px]'],
            ['w-12', 'w-[114px]'],
            ['w-6', 'w-[154px]'],
          ].map(([a, b], i) => (
            <span key={i} className="flex justify-between">
              <Bone className={`h-[11px] ${a}`} />
              <Bone className={`h-[11px] ${b}`} />
            </span>
          ))}
        </span>
      </div>
      <div className="flex gap-2 pt-5 pb-4">
        <span className="flex size-14 shrink-0 items-center justify-center rounded-[10px] border border-hairline">
          <Bone className="h-2.5 w-[30px]" />
        </span>
        <Bone className="h-14 flex-1 rounded-full" />
        <Bone className="h-14 flex-1 rounded-full" />
      </div>
      <dl className="flex flex-col gap-2.5 border-t border-hairline pt-4">
        {[
          ['배송', 'w-[187px]'],
          ['소재', 'w-[189px]'],
          ['교환·반품', 'w-[139px]'],
        ].map(([label, w]) => (
          <div key={label} className="flex items-start gap-6">
            <dt className="w-16 text-caption text-subtle">{label}</dt>
            <Bone className={`mt-1 h-[11px] ${w}`} />
          </div>
        ))}
      </dl>
    </div>
  );
}

// 피그마 03 Product Detail · Loading(29:1765)
export default function Loading() {
  return (
    <LoadingMain className="flex flex-col">
      <div className="flex pb-16">
        <div className="flex w-[560px] shrink-0 flex-col gap-3">
          <Bone className="h-[672px] w-full rounded-md" />
          <span className="flex gap-2">
            {[0, 1, 2, 3].map((i) => (
              <Bone key={i} className={`h-[77px] w-16 rounded-md ${i === 0 ? 'border border-ink' : ''}`} />
            ))}
          </span>
        </div>
        <Info />
      </div>

      <section className="flex flex-col gap-3 pb-16">
        <TitleSkeleton label="SIZE" title="사이즈별 실측표" subtitle="단위 cm" />
        <div className="border-t-2 border-brand">
          {TABLE_FIRST_COL.map((first, row) => (
            <div key={row} className="grid h-[41px] grid-cols-5 border-b border-hairline">
              {[first, ...(row === 0 ? TABLE_HEAD : ['w-7', 'w-7', 'w-7', 'w-7'])].map((w, col) => (
                <span key={col} className="flex items-center justify-center">
                  <Bone className={`h-3 ${w}`} />
                </span>
              ))}
            </div>
          ))}
        </div>
      </section>

      <RulerDivider className={FULL_RULER} />

      <section className="flex flex-col gap-5 py-16">
        <TitleSkeleton label="DETAIL" title="상세 설명" />
        <Bone className="h-4 w-full" />
        <Bone className="h-4 w-[1080px]" />
        <Bone className="h-4 w-[640px]" />
      </section>

      <RulerDivider className={FULL_RULER} />

      <section className="flex flex-col gap-5 py-16">
        <TitleSkeleton label="INSIGHT" title="Fitory 분석" />
        <div className="flex gap-5">
          <div className="flex h-[203px] flex-1 flex-col gap-3 rounded-2xl bg-surface px-7 pt-6">
            <span className="flex justify-between">
              <Bone className="h-3 w-[88px]" />
              <Bone className="h-[11px] w-[171px]" />
            </span>
            <span className="flex justify-between">
              {['w-[45px]', 'w-[52px]', 'w-[52px]', 'w-[23px]'].map((w, i) => (
                <Bone key={i} className={`h-2.5 ${w}`} />
              ))}
            </span>
          </div>
          <div className="flex h-[203px] flex-1 flex-col gap-3.5 rounded-2xl border border-hairline px-7 pt-6">
            <Bone className="h-3 w-[126px]" />
            {['w-[152px]', 'w-[139px]', 'w-[149px]'].map((w) => (
              <span key={w} className="flex flex-col gap-0.5">
                <Bone className={`h-3 ${w}`} />
                <Bone className="h-[11px] w-[260px]" />
              </span>
            ))}
            <Bone className="h-2.5 w-[260px]" />
          </div>
        </div>
      </section>

      <RulerDivider className={FULL_RULER} />

      <section className="flex flex-col gap-5 pt-16 pb-4">
        <TitleSkeleton label="REVIEW" title="후기" more="전체 보기" />
        <div className="flex h-[97px] items-center gap-12 rounded-2xl bg-surface px-7">
          <span className="flex flex-col items-center gap-0.5">
            <Bone className="h-6 w-[75px]" />
            <Bone className="h-[11px] w-[46px]" />
          </span>
          <span className="flex flex-col gap-2">
            {['w-[72%]', 'w-[18%]', 'w-[10%]'].map((fill) => (
              <span key={fill} className="flex items-center gap-3">
                <Bone className="h-[11px] w-14" />
                <span className="block h-1.5 w-[360px] rounded-full bg-canvas">
                  <span className={`block h-full rounded-full bg-skeleton ${fill}`} />
                </span>
                <Bone className="h-[11px] w-[27px]" />
              </span>
            ))}
          </span>
        </div>
        <div className="flex gap-5 border-t border-hairline">
          {['w-[237px]', 'w-[232px]'].map((w) => (
            <div key={w} className="flex flex-1 flex-col gap-2.5 pt-5">
              <span className="flex gap-2">
                <Bone className="h-[11px] w-[65px]" />
                <Bone className="h-[11px] w-[26px]" />
              </span>
              <span className="flex gap-2">
                <Bone className="size-[88px] rounded-md" />
                <Bone className="size-[88px] rounded-md" />
              </span>
              <Bone className={`h-[11px] ${w}`} />
              <Bone className="h-3 w-[260px]" />
            </div>
          ))}
        </div>
      </section>
    </LoadingMain>
  );
}
