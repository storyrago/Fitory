import Link from 'next/link';
import { buttonClass } from './Button';

export type Illustration = 'hanger' | 'search-ruler' | 'box' | 'heart-tape' | 'star' | 'broken-tape';

type Props = {
  /** 비우면 그림 없이 문구만 보인다 */
  illustration?: Illustration;
  message: string;
  description?: string;
  action?: { href: string; text: string };
};

/** 피그마 EmptyState(40:7949). */
export function EmptyState({ illustration, message, description, action }: Props) {
  return (
    <div className="flex flex-col items-center gap-5 py-20 text-center">
      {illustration && (
        // eslint-disable-next-line @next/next/no-img-element -- 고정 크기 SVG라 최적화가 필요 없다
        <img src={`/illustrations/${illustration}.svg`} alt="" width={160} height={120} />
      )}
      <div className="flex flex-col gap-1.5">
        <p className="text-body font-bold">{message}</p>
        {description && <p className="text-small text-muted">{description}</p>}
      </div>
      {action && (
        <Link href={action.href} className={buttonClass('outline', 'w-60')}>
          {action.text}
        </Link>
      )}
    </div>
  );
}
