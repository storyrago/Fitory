'use client';

import { useState, type FormEvent } from 'react';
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
};

/** 표기 체계별 묶음(optgroup)으로 라벨을 고른다. 값은 "체계:라벨"이다. */
function SizeSelect({ id, label, value, onChange, systems, options }: SelectProps) {
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <select id={id} name={id} value={value} onChange={(e) => onChange(e.target.value)}>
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
    </div>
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
    <form onSubmit={submit} noValidate>
      <SizeSelect id="topSize" label="상의 사이즈" value={top} onChange={setTop} systems={TOP_SYSTEMS} options={options} />
      <SizeSelect id="bottomSize" label="바지 사이즈" value={bottom} onChange={setBottom} systems={BOTTOM_SYSTEMS}
                  options={options} />
      {/* 문자 표기는 KS K 0050에 있는 M·L·XL만 받는다. */}
      <p className="muted">S나 XXL을 입는다면 상의는 숫자(90, 110), 바지는 허리 인치로 고릅니다.</p>
      <div className="field">
        <label htmlFor="usualFit">주로 입는 핏 (선택)</label>
        <select id="usualFit" name="usualFit" value={usualFit} onChange={(e) => setUsualFit(e.target.value as Fit | '')}>
          <option value="">선택 안 함 (레귤러로 계산)</option>
          {FIT_CHOICES.map((f) => (
            <option key={f.value} value={f.value}>
              {f.label}
            </option>
          ))}
        </select>
      </div>
      {error && (
        <p className="form-error" role="alert">
          {error}
        </p>
      )}
      {saved && (
        <p className="field-ok" role="status">
          평소 사이즈를 저장했습니다.
        </p>
      )}
      <div className="form-actions">
        <button type="submit" className={buttonClass('primary')} disabled={submitting}>
          저장
        </button>
        {next !== undefined && (
          <button type="button" className={buttonClass('outline')} onClick={() => (window.location.href = next)}>
            건너뛰기
          </button>
        )}
      </div>
    </form>
  );
}
