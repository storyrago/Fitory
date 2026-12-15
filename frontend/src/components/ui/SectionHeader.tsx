import Link from 'next/link';

type Props = {
  /** 영문 라벨. 예: TOP */
  label: string;
  title: string;
  subtitle?: string;
  more?: { href: string; text: string };
};

/** 피그마 SectionHeader(40:1300). */
export function SectionHeader({ label, title, subtitle, more }: Props) {
  return (
    <div className="flex items-end justify-between gap-6">
      <div className="flex flex-col gap-1.5">
        <p className="font-display text-[13px] font-bold text-brand">{label}</p>
        <h2 className="text-display font-bold">{title}</h2>
        {subtitle && <p className="text-small text-muted">{subtitle}</p>}
      </div>
      {more && (
        <Link
          href={more.href}
          className="inline-flex shrink-0 items-center gap-1 text-small font-bold text-brand underline underline-offset-4"
        >
          {more.text}
          <span aria-hidden="true">→</span>
        </Link>
      )}
    </div>
  );
}
