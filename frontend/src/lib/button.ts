export type ButtonVariant = 'primary' | 'outline';

const BASE =
  'inline-flex h-[52px] cursor-pointer items-center justify-center gap-2 rounded-md px-5 text-body font-bold ' +
  'disabled:cursor-not-allowed disabled:opacity-40';

const VARIANTS: Record<ButtonVariant, string> = {
  primary: 'bg-brand text-white',
  outline: 'border-[1.5px] border-brand bg-white text-brand',
};

/** 피그마 Button(5:48) 모양. <button>, <Link>, <a>에 함께 쓴다. */
export function buttonClass(variant: ButtonVariant = 'primary', extra?: string): string {
  return [BASE, VARIANTS[variant], extra].filter(Boolean).join(' ');
}
