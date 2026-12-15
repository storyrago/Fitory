'use client';

import { useState, type FormEvent } from 'react';
import { Field } from '@/components/ui/Field';
import { fieldErrors, request } from '@/lib/client-api';
import { safeRedirect } from '@/lib/redirect';
import { buttonClass } from '@/components/ui/Button';

// 입력 중 안내용이다. 최종 검사는 서버가 한다
const PASSWORD_RULES = [
  { label: '8자 이상 64자 이하', test: (v: string) => v.length >= 8 && v.length <= 64 },
  { label: '영문 포함', test: (v: string) => /[a-zA-Z]/.test(v) },
  { label: '숫자 포함', test: (v: string) => /[0-9]/.test(v) },
  { label: '특수문자 포함', test: (v: string) => /[^a-zA-Z0-9\s]/.test(v) },
];

const EMPTY = { email: '', password: '', passwordConfirm: '', name: '', phone: '' };

export default function SignupPage() {
  const [form, setForm] = useState(EMPTY);
  const [termsAgreed, setTermsAgreed] = useState(false);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState('');
  const [availability, setAvailability] = useState<'unknown' | 'available' | 'taken'>('unknown');
  const [submitting, setSubmitting] = useState(false);

  function change(name: keyof typeof EMPTY, value: string) {
    setForm((prev) => ({ ...prev, [name]: value }));
    setErrors((prev) => ({ ...prev, [name]: '' }));
    if (name === 'email') {
      setAvailability('unknown');
    }
  }

  async function checkEmail() {
    const result = await request<{ available: boolean }>(
      'GET',
      `/api/members/email-availability?email=${encodeURIComponent(form.email)}`,
    );
    if (result.ok) {
      setAvailability(result.data.available ? 'available' : 'taken');
    } else {
      setFormError(result.error.message);
    }
  }

  /** 가입한 계정으로 바로 로그인하고 평소 사이즈 입력으로 보낸다. 입력을 마치면 원래 가려던 곳으로 간다. */
  async function startOnboarding() {
    const next = safeRedirect(new URLSearchParams(window.location.search).get('redirect'));
    const onboarding = `/onboarding/size?next=${encodeURIComponent(next)}`;
    const login = await request('POST', '/api/auth/login', { email: form.email, password: form.password });
    window.location.href = login.ok ? onboarding : `/login?redirect=${encodeURIComponent(onboarding)}`;
  }

  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (form.password !== form.passwordConfirm) {
      return;
    }
    setSubmitting(true);
    const result = await request('POST', '/api/members', {
      email: form.email,
      password: form.password,
      name: form.name,
      phone: form.phone,
      termsAgreed,
    });
    if (result.ok) {
      // 이동할 때까지 버튼을 막아 두 번 가입하지 않게 한다
      await startOnboarding();
      return;
    }
    setSubmitting(false);
    setErrors(fieldErrors(result.error));
    setFormError(result.error.fieldErrors.length > 0 ? '' : result.error.message);
  }

  const mismatch = form.passwordConfirm !== '' && form.password !== form.passwordConfirm;

  return (
    <main className="form">
      <h1>회원가입</h1>
      <form onSubmit={submit} noValidate>
        <div className="field-row">
          <Field label="이메일" name="email" type="email" value={form.email}
                 onChange={(e) => change('email', e.target.value)} error={errors.email} />
          <button type="button" className={buttonClass('outline')} onClick={checkEmail} disabled={form.email === ''}>
            중복 확인
          </button>
        </div>
        {availability === 'available' && <p className="field-ok">사용할 수 있는 이메일입니다.</p>}
        {availability === 'taken' && <p className="field-error">이미 가입된 이메일입니다.</p>}

        <Field label="비밀번호" name="password" type="password" value={form.password}
               onChange={(e) => change('password', e.target.value)} error={errors.password} />
        <ul className="rules">
          {PASSWORD_RULES.map((rule) => (
            <li key={rule.label} className={rule.test(form.password) ? 'ok' : undefined}>
              {rule.label}
            </li>
          ))}
        </ul>

        <Field label="비밀번호 확인" name="passwordConfirm" type="password" value={form.passwordConfirm}
               onChange={(e) => change('passwordConfirm', e.target.value)}
               error={mismatch ? '비밀번호가 일치하지 않습니다.' : undefined} />
        <Field label="이름" name="name" value={form.name}
               onChange={(e) => change('name', e.target.value)} error={errors.name} />
        <Field label="휴대폰 번호" name="phone" type="tel" placeholder="숫자만 입력" value={form.phone}
               onChange={(e) => change('phone', e.target.value)} error={errors.phone} />

        <div className="field">
          <label>
            <input type="checkbox" checked={termsAgreed} onChange={(e) => setTermsAgreed(e.target.checked)} />{' '}
            약관에 동의합니다
          </label>
          {errors.termsAgreed && (
            <p className="field-error" role="alert">
              {errors.termsAgreed}
            </p>
          )}
        </div>

        {formError && (
          <p className="form-error" role="alert">
            {formError}
          </p>
        )}
        <button type="submit" className={buttonClass('primary')} disabled={submitting}>
          가입하기
        </button>
      </form>
    </main>
  );
}
