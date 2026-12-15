import { useId } from 'react';

/** 피그마 RulerDivider(40:1492). 장식이라 읽지 않는다. */
export function RulerDivider({ className }: { className?: string }) {
  const id = useId();
  return (
    <svg aria-hidden="true" className={['block h-3 w-full text-brand', className].filter(Boolean).join(' ')}>
      <defs>
        <pattern id={id} width="40" height="12" patternUnits="userSpaceOnUse">
          <path
            d="M0.5 0V12 M8.5 7V12 M16.5 7V12 M24.5 7V12 M32.5 7V12"
            stroke="currentColor"
            strokeWidth="1"
          />
        </pattern>
      </defs>
      <rect width="100%" height="12" fill={`url(#${id})`} />
      <line x1="0" y1="11.5" x2="100%" y2="11.5" stroke="currentColor" strokeWidth="1" />
    </svg>
  );
}
