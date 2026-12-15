'use client';

import { useState, type FormEvent } from 'react';
import { Field } from '@/components/ui/Field';
import { fieldErrors, redirectToLoginIfExpired, request, type ApiResult } from '@/lib/client-api';
import type { Address } from '@/lib/types';
import { buttonClass } from '@/components/ui/Button';
import { EmptyState } from '@/components/ui/EmptyState';

/** 배송지 카드 안의 작은 버튼(피그마 Btn). */
const SMALL_BUTTON = 'cursor-pointer rounded-md border border-hairline bg-white px-3 py-[7px] text-caption';

const BASE = '/api/members/me/addresses';
const EMPTY = { label: '', recipient: '', phone: '', zipcode: '', address1: '', address2: '' };

export default function AddressManager({ initial }: { initial: Address[] }) {
  // 서버가 그려 준 목록으로 시작하고, 바꿀 때마다 그 자리에서 다시 읽어 온다
  const [addresses, setAddresses] = useState(initial);
  const [form, setForm] = useState(EMPTY);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState('');

  function change(name: keyof typeof EMPTY, value: string) {
    setForm((prev) => ({ ...prev, [name]: value }));
  }

  /** 변경 요청의 결과를 처리한다. 성공하면 목록을 다시 읽고 true를 돌려준다. */
  async function apply(result: ApiResult<unknown>): Promise<boolean> {
    if (redirectToLoginIfExpired(result)) {
      return false;
    }
    if (!result.ok) {
      setErrors(fieldErrors(result.error));
      setFormError(result.error.fieldErrors.length > 0 ? '' : result.error.message);
      return false;
    }
    setErrors({});
    setFormError('');
    const list = await request<Address[]>('GET', BASE);
    if (list.ok) {
      setAddresses(list.data);
    }
    return true;
  }

  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const result =
      editingId === null ? await request('POST', BASE, form) : await request('PUT', `${BASE}/${editingId}`, form);
    if (await apply(result)) {
      setForm(EMPTY);
      setEditingId(null);
    }
  }

  function startEdit(a: Address) {
    setEditingId(a.id);
    setErrors({});
    setForm({ label: a.label, recipient: a.recipient, phone: a.phone, zipcode: a.zipcode,
              address1: a.address1, address2: a.address2 ?? '' });
  }

  function cancelEdit() {
    setEditingId(null);
    setErrors({});
    setForm(EMPTY);
  }

  return (
    <>
      {addresses.length === 0 ? (
        <EmptyState message="등록된 배송지가 없습니다." />
      ) : (
        <ul className="address-list grid grid-cols-2 gap-5" aria-label="배송지 목록">
          {addresses.map((a) => (
            <li key={a.id} className="flex flex-col gap-2 border-t-2 border-brand p-6">
              <div className="flex items-center gap-2">
                <strong className="text-body font-bold">{a.label}</strong>
                {a.defaultAddress && <span className="rounded-sm bg-lime px-2 py-0.5 text-caption">기본 배송지</span>}
              </div>
              <p className="text-small">
                {a.recipient} / {a.phone}
              </p>
              <p className="text-small text-muted">
                ({a.zipcode}) {a.address1} {a.address2}
              </p>
              <div className="flex gap-2 pt-2">
                <button type="button" className={SMALL_BUTTON} onClick={() => startEdit(a)}>
                  수정
                </button>
                {!a.defaultAddress && (
                  <button type="button" className={SMALL_BUTTON}
                          onClick={async () => apply(await request('PUT', `${BASE}/${a.id}/default`))}>
                    기본으로 지정
                  </button>
                )}
                <button type="button" className={SMALL_BUTTON}
                        onClick={async () => apply(await request('DELETE', `${BASE}/${a.id}`))}>
                  삭제
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}

      <section className="flex flex-col gap-5" aria-labelledby="address-form-heading">
        <h2 id="address-form-heading" className="text-title font-bold">
          {editingId === null ? '새 배송지' : '배송지 수정'}
        </h2>
        <form className="flex w-[440px] flex-col gap-5" onSubmit={submit} noValidate>
          <Field label="배송지명" name="label" value={form.label}
                 onChange={(e) => change('label', e.target.value)} error={errors.label} />
          <Field label="수령인" name="recipient" value={form.recipient}
                 onChange={(e) => change('recipient', e.target.value)} error={errors.recipient} />
          <Field label="연락처" name="phone" type="tel" placeholder="숫자만 입력" value={form.phone}
                 onChange={(e) => change('phone', e.target.value)} error={errors.phone} />
          <Field label="우편번호" name="zipcode" value={form.zipcode}
                 onChange={(e) => change('zipcode', e.target.value)} error={errors.zipcode} />
          <Field label="주소" name="address1" value={form.address1}
                 onChange={(e) => change('address1', e.target.value)} error={errors.address1} />
          <Field label="상세주소" name="address2" value={form.address2}
                 onChange={(e) => change('address2', e.target.value)} error={errors.address2} />
          {formError && (
            <p className="text-caption text-danger" role="alert">
              {formError}
            </p>
          )}
          <div className="flex gap-2">
            <button type="submit" className={buttonClass('primary', 'w-60')}>
              {editingId === null ? '배송지 추가' : '수정 저장'}
            </button>
            {editingId !== null && (
              <button type="button" className={buttonClass('outline', 'w-60')} onClick={cancelEdit}>
                취소
              </button>
            )}
          </div>
        </form>
      </section>
    </>
  );
}
