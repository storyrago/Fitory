import { Bone } from './Bone';

type Props = {
  /** 영문 라벨. 주소에 따라 바뀌면 비워서 막대로 보인다 */
  label?: string;
  /** 한글 제목. 데이터에 따라 바뀌면 비워서 막대로 보인다 */
  title?: string;
  subtitle?: string;
  more?: string;
};

/** 피그마 SectionHeader(40:1300) 모양. 로딩 중이라 제목(heading)이 아닌 글자로 그린다. */
export function TitleSkeleton({ label, title, subtitle, more }: Props) {
  return (
    <div className="flex items-end justify-between gap-6">
      <div className="flex flex-col gap-1.5">
        {label ? (
          <p className="font-display text-[13px] font-bold text-brand">{label}</p>
        ) : (
          <Bone className="my-0.5 h-3 w-14" />
        )}
        {title ? (
          <p className="text-display font-bold">{title}</p>
        ) : (
          <span className="flex h-[39px] items-center">
            <Bone className="h-7 w-[220px]" />
          </span>
        )}
        {subtitle && <p className="text-small text-muted">{subtitle}</p>}
      </div>
      {more && (
        <span className="inline-flex shrink-0 items-center gap-1 text-small font-bold text-brand underline underline-offset-4">
          {more}
          <span>→</span>
        </span>
      )}
    </div>
  );
}
