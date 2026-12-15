type Props = {
  /** 영문 라벨. 예: SEARCH */
  label: string;
  title: string;
  subtitle?: string;
};

/** 화면 제목. 피그마 SectionHeader(40:1300) 모양을 h1으로 쓴다. */
export default function PageTitle({ label, title, subtitle }: Props) {
  return (
    <div className="flex flex-col gap-1.5">
      <p className="font-display text-[13px] font-bold text-brand">{label}</p>
      <h1 className="text-display font-bold">{title}</h1>
      {subtitle && <p className="text-small text-muted">{subtitle}</p>}
    </div>
  );
}
