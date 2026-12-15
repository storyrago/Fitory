'use client';

import { useState, type FormEvent } from 'react';
import { Field } from '@/components/ui/Field';
import { fieldErrors, redirectToLoginIfExpired, request } from '@/lib/client-api';
import type { Member } from '@/lib/types';
import { buttonClass } from '@/components/ui/Button';

export default function ProfileForm({ member }: { member: Member }) {
  // 서버가 그려 준 초기값으로 시작한다
  const [name, setName] = useState(member.name);
  const [phone, setPhone] = useState(member.phone);
  const [newPassword, setNewPassword] = useState('');
  const [currentPassword, setCurrentPassword] = useState('');
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState('');
  const [saved, setSaved] = useState(false);

  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setSaved(false);
    const result = await request<Member>('PATCH', '/api/members/me', {
      currentPassword,
      name,
      phone,
      newPassword: newPassword === '' ? null : newPassword,
    });
    if (redirectToLoginIfExpired(result)) {
      return;
    }
    if (!result.ok) {
      setErrors(fieldErrors(result.error));
      setFormError(result.error.fieldErrors.length > 0 ? '' : result.error.message);
      return;
    }
    setErrors({});
    setFormError('');
    setNewPassword('');
    setCurrentPassword('');
    setSaved(true);
  }

  return (
    <form onSubmit={submit} noValidate className="flex w-[440px] flex-col gap-5">
      <Field label="이메일" name="email" type="email" value={member.email} readOnly
             className="read-only:bg-surface" />
      <Field label="이름" name="name" value={name} onChange={(e) => setName(e.target.value)} error={errors.name} />
      <Field label="휴대폰 번호" name="phone" type="tel" value={phone}
             onChange={(e) => setPhone(e.target.value)} error={errors.phone} />
      <Field label="새 비밀번호" name="newPassword" type="password" placeholder="바꾸지 않으려면 비워 두세요"
             value={newPassword} onChange={(e) => setNewPassword(e.target.value)} error={errors.newPassword} />
      <Field label="현재 비밀번호" name="currentPassword" type="password" value={currentPassword}
             onChange={(e) => setCurrentPassword(e.target.value)} error={errors.currentPassword} />
      {formError && (
        <p className="text-caption text-danger" role="alert">
          {formError}
        </p>
      )}
      {saved && (
        <p className="text-small text-positive" role="status">
          회원정보를 수정했습니다.
        </p>
      )}
      <button type="submit" className={buttonClass('primary', 'w-60')}>
        저장
      </button>
    </form>
  );
}
