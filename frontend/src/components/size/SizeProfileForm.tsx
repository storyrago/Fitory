'use client';

import { useState, type FormEvent, type ReactNode } from 'react';
import { redirectToLoginIfExpired, request } from '@/lib/client-api';
import {
  BOTTOM_SYSTEMS,
  FIT_CHOICES,
  TOP_SYSTEMS,
  encodeChoice,
  groupLabel,
  optionText,
  profileBody,
  type Fit,
  type SizeOptions,
  type SizeProfile,
  type SizeSystem,
} from '@/lib/size';
import { buttonClass } from '@/components/ui/Button';

type SelectProps = {
  id: string;
  label: string;
  value: string;
  onChange: (value: string) => void;
  systems: { system: SizeSystem; name: string }[];
  options: SizeOptions;
  onboarding: boolean;
};

/** 피그마 Select(40:4323). 아래 화살표는 그림으로 겹쳐 둔다. */
function selectClass(value: string): string {
  return [
    'h-[52px] w-full cursor-pointer appearance-none rounded-md border border-hairline bg-white pr-10 pl-4 text-body',
    'focus:border-brand focus:outline-none',
    value === '' ? 'text-subtle' : 'text-ink',
  ].join(' ');
}

type FrameProps = { id: string; label: string; onboarding: boolean; children: ReactNode };

/** 온보딩(40:4317)은 16px 파랑 화살표, 사이즈 관리(40:8207)는 20px 회색 화살표다. */
function SelectFrame({ id, label, onboarding, children }: FrameProps) {
  return (
    <div className="flex flex-col gap-2">
      <label htmlFor={id} className="text-small font-bold">
        {label}
      </label>
      <div className="relative">
        {children}
        {onboarding ? (
          // eslint-disable-next-line @next/next/no-img-element -- 고정 크기 SVG라 최적화가 필요 없다
          <img src="/icons/chevron-down-16.svg" alt="" width={16} height={16}
               className="pointer-events-none absolute top-1/2 right-[17px] -translate-y-1/2" />
        ) : (
          // eslint-disable-next-line @next/next/no-img-element -- 고정 크기 SVG라 최적화가 필요 없다
          <img src="/icons/chevron-down-20.svg" alt="" width={20} height={20}
               className="pointer-events-none absolute top-1/2 right-[17px] -translate-y-1/2" />
        )}
      </div>
    </div>
  );
}

/** 표기 체계별 묶음(optgroup)으로 라벨을 고른다. 값은 "체계:라벨"이다. */
function SizeSelect({ id, label, value, onChange, systems, options, onboarding }: SelectProps) {
  return (
    <SelectFrame id={id} label={label} onboarding={onboarding}>
      <select id={id} name={id} value={value} onChange={(e) => onChange(e.target.value)} className={selectClass(value)}>
        <option value="">선택 안 함</option>
        {systems.map(({ system, name }) => {
          const labels = options[system] ?? [];
          return (
            <optgroup key={system} label={groupLabel(name, labels)}>
              {labels.map((l) => (
                <option key={l} value={encodeChoice(system, l)}>
                  {optionText(system, l)}
                </option>
              ))}
            </optgroup>
          );
        })}
      </select>
    </SelectFrame>
  );
}

type Props = {
  options: SizeOptions;
  initial: SizeProfile;
  /** 온보딩에서만 준다. 저장하거나 건너뛰면 이 주소로 간다. */
  next?: string;
};

export default function SizeProfileForm({ options, initial, next }: Props) {
  const [top, setTop] = useState(encodeChoice(initial.topSystem, initial.topLabel));
  const [bottom, setBottom] = useState(encodeChoice(initial.bottomSystem, initial.bottomLabel));
  const [usualFit, setUsualFit] = useState<Fit | ''>(initial.usualFit ?? '');
  const [error, setError] = useState('');
  const [saved, setSaved] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const onboarding = next !== undefined;

  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setSaved(false);
    setSubmitting(true);
    const result = await request<SizeProfile>('PUT', '/api/sizes/profile', profileBody(top, bottom, usualFit));
    if (redirectToLoginIfExpired(result)) {
      return;
    }
    if (!result.ok) {
      setSubmitting(false);
      setError(result.error.message);
      return;
    }
    if (next !== undefined) {
      window.location.href = next;
      return;
    }
    setSubmitting(false);
    setError('');
    setSaved(true);
  }

  return (
    <form onSubmit={submit} noValidate className={onboarding ? 'flex flex-col gap-6' : 'flex w-[440px] flex-col gap-5'}>
      <div className="flex flex-col gap-5">
        <SizeSelect id="topSize" label="상의 사이즈" value={top} onChange={setTop} systems={TOP_SYSTEMS}
                    options={options} onboarding={onboarding} />
        <SizeSelect id="bottomSize" label="바지 사이즈" value={bottom} onChange={setBottom} systems={BOTTOM_SYSTEMS}
                    options={options} onboarding={onboarding} />
        {/* 문자 표기는 KS K 0050에 있는 M·L·XL만 받는다. */}
        <p className="text-caption text-muted">S나 XXL을 입는다면 상의는 숫자(90, 110), 바지는 허리 인치로 고릅니다.</p>
        <SelectFrame id="usualFit" label="주로 입는 핏 (선택)" onboarding={onboarding}>
          <select id="usualFit" name="usualFit" value={usualFit} className={selectClass(usualFit)}
                  onChange={(e) => setUsualFit(e.target.value as Fit | '')}>
            <option value="">선택 안 함 (레귤러로 계산)</option>
            {FIT_CHOICES.map((f) => (
              <option key={f.value} value={f.value}>
                {f.label}
              </option>
            ))}
          </select>
        </SelectFrame>
        {error && (
          <p className="text-caption text-danger" role="alert">
            {error}
          </p>
        )}
        {saved && (
          <p className="text-small text-positive" role="status">
            평소 사이즈를 저장했습니다.
          </p>
        )}
      </div>
      <div className="flex gap-2">
        <button type="submit" className={buttonClass('primary', onboarding ? 'min-w-0 flex-1' : 'w-60')}
                disabled={submitting}>
          저장
        </button>
        {next !== undefined && (
          <button type="button" className={buttonClass('outline', 'min-w-0 flex-1')}
                  onClick={() => (window.location.href = next)}>
            건너뛰기
          </button>
        )}
      </div>
    </form>
  );
}
