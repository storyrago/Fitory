import type { InputHTMLAttributes } from 'react';

type Props = { label: string; name: string; error?: string } & InputHTMLAttributes<HTMLInputElement>;

/** 피그마 Field(40:1514). 라벨, 입력칸, 오류 문구. */
export function Field({ label, name, error, className, ...input }: Props) {
  return (
    <div className="flex flex-col gap-2">
      <label htmlFor={name} className="text-small font-bold">
        {label}
      </label>
      <input
        id={name}
        name={name}
        type="text"
        aria-invalid={error ? true : undefined}
        className={[
          'h-[52px] rounded-md border bg-white px-4 text-body placeholder:text-subtle',
          'focus:border-brand focus:outline-none',
          error ? 'border-danger' : 'border-hairline',
          className,
        ]
          .filter(Boolean)
          .join(' ')}
        {...input}
      />
      {error && (
        <p className="text-caption text-danger" role="alert">
          {error}
        </p>
      )}
    </div>
  );
}
