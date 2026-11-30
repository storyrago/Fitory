import type { InputHTMLAttributes } from 'react';

type Props = { label: string; name: string; error?: string } & InputHTMLAttributes<HTMLInputElement>;

export function Field({ label, name, error, ...input }: Props) {
  return (
    <div className="field">
      <label htmlFor={name}>{label}</label>
      <input id={name} name={name} type="text" {...input} />
      {error && (
        <p className="field-error" role="alert">
          {error}
        </p>
      )}
    </div>
  );
}
