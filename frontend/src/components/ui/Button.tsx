import type { ButtonHTMLAttributes } from 'react';
import { buttonClass, type ButtonVariant } from '@/lib/button';

export { buttonClass, type ButtonVariant };

type Props = { variant?: ButtonVariant } & ButtonHTMLAttributes<HTMLButtonElement>;

export function Button({ variant = 'primary', className, type = 'button', ...rest }: Props) {
  return <button type={type} className={buttonClass(variant, className)} {...rest} />;
}
