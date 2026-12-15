'use client';

import { useState, type FormEvent } from 'react';
import { Field } from '@/components/ui/Field';
import { fieldErrors, redirectToLoginIfExpired, request } from '@/lib/client-api';
import { buttonClass } from '@/components/ui/Button';

export default function WithdrawForm() {
  const [currentPassword, setCurrentPassword] = useState('');
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState('');

  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const result = await request('DELETE', '/api/members/me', { currentPassword });
    if (redirectToLoginIfExpired(result)) {
      return;
    }
    if (!result.ok) {
      setErrors(fieldErrors(result.error));
      setFormError(result.error.fieldErrors.length > 0 ? '' : result.error.message);
      return;
    }
    // 쿠키가 지워졌다. 상단을 다시 그리기 위해 새로 불러온다
    window.location.href = '/';
  }

  return (
    <form onSubmit={submit} noValidate className="flex flex-col gap-5">
      <Field label="현재 비밀번호" name="currentPassword" type="password" value={currentPassword}
             onChange={(e) => setCurrentPassword(e.target.value)} error={errors.currentPassword} />
      {formError && (
        <p className="text-caption text-danger" role="alert">
          {formError}
        </p>
      )}
      <button type="submit" className={buttonClass('primary', 'w-60')}>
        탈퇴하기
      </button>
    </form>
  );
}
