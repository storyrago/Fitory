'use client';

import { useState, type FormEvent } from 'react';
import { Field } from '@/components/ui/Field';
import { request } from '@/lib/client-api';
import { buttonClass } from '@/components/ui/Button';

export default function LoginForm({ redirectTo }: { redirectTo: string }) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setSubmitting(true);
    const result = await request('POST', '/api/auth/login', { email, password });
    if (result.ok) {
      // 상단의 로그인 상태를 다시 그리기 위해 새로 불러온다
      window.location.href = redirectTo;
      return;
    }
    setSubmitting(false);
    setError(result.error.fieldErrors[0]?.message ?? result.error.message);
  }

  return (
    <form onSubmit={submit} noValidate className="flex flex-col gap-6">
      <div className="flex flex-col gap-5">
        <Field label="이메일" name="email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} />
        <Field label="비밀번호" name="password" type="password" value={password}
               onChange={(e) => setPassword(e.target.value)} />
        {error && (
          <p className="text-caption text-danger" role="alert">
            {error}
          </p>
        )}
      </div>
      <button type="submit" className={buttonClass('primary', 'w-full')} disabled={submitting}>
        로그인
      </button>
    </form>
  );
}
