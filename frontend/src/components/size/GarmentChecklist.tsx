'use client';

import { useEffect, useState } from 'react';
import { Checkbox } from '@/components/form/Checkbox';
import { redirectToLoginIfExpired, request } from '@/lib/client-api';
import {
  categoryLabel,
  FIT_FEEDBACK_CHOICES,
  fitLabel,
  garmentLabel,
  nextFitFeedback,
  type FitFeedback,
  type ReferenceGarment,
} from '@/lib/size';
import type { CategoryCode } from '@/lib/types';

type Props = { category: CategoryCode; onChanged?: () => void; fitFeedback?: boolean };

/**
 * 같은 카테고리의 기준 옷. 체크를 해제한 옷은 추천에 쓰지 않는다. 모두 취소된 옷은 size가 목록에서 빼고 준다.
 * fitFeedback이면 옷마다 [큼] [잘 맞음] [작음]을 보여 준다. 누르면 바로 선택 상태로 보이고, 저장에 실패하면 되돌린다.
 */
export default function GarmentChecklist({ category, onChanged, fitFeedback = false }: Props) {
  const [garments, setGarments] = useState<ReferenceGarment[] | null>(null);
  const [error, setError] = useState('');

  useEffect(() => {
    let stopped = false;
    async function load() {
      const result = await request<ReferenceGarment[]>('GET', `/api/sizes/garments?category=${category}`);
      if (stopped) {
        return;
      }
      if (result.ok) {
        setGarments(result.data);
      } else {
        setError('구매한 옷 목록을 불러오지 못했습니다.');
      }
    }
    load();
    return () => {
      stopped = true;
    };
  }, [category]);

  function replace(updated: ReferenceGarment) {
    setGarments((prev) => prev?.map((g) => (g.id === updated.id ? updated : g)) ?? null);
  }

  async function toggle(garment: ReferenceGarment, included: boolean) {
    const result = await request<ReferenceGarment>('PATCH', `/api/sizes/garments/${garment.id}`, { included });
    if (redirectToLoginIfExpired(result)) {
      return;
    }
    if (!result.ok) {
      setError(result.error.message);
      return;
    }
    setError('');
    replace(result.data);
    onChanged?.();
  }

  async function mark(garment: ReferenceGarment, clicked: FitFeedback) {
    const next = nextFitFeedback(garment.fitFeedback, clicked);
    replace({ ...garment, fitFeedback: next });
    const result = await request<ReferenceGarment>('PUT', `/api/sizes/garments/${garment.id}/fit-feedback`, {
      fitFeedback: next,
    });
    if (redirectToLoginIfExpired(result)) {
      return;
    }
    if (!result.ok) {
      replace(garment);
      setError('저장하지 못했습니다');
      return;
    }
    setError('');
    replace(result.data);
    onChanged?.();
  }

  if (garments === null) {
    return error ? (
      <p className="text-caption text-danger" role="alert">
        {error}
      </p>
    ) : (
      <p className="text-small text-muted">불러오는 중입니다.</p>
    );
  }
  if (garments.length === 0) {
    return <p className="text-small text-muted">{categoryLabel(category)} 구매 기록이 없습니다.</p>;
  }
  return (
    <>
      <ul className="garment-list" aria-label={`${categoryLabel(category)} 기준 옷`}>
        {garments.map((g) => (
          <li key={g.id} className="flex items-center gap-3 border-b border-hairline py-3.5">
            <Checkbox id={`garment-${g.id}`} checked={g.included} onChange={(e) => toggle(g, e.target.checked)} />
            <p className="min-w-0 flex-1 text-small">
              <label htmlFor={`garment-${g.id}`} className="cursor-pointer">
                {garmentLabel(g)}
              </label>
              <span className="text-muted">
                {' '}
                · {fitLabel(category, g.fit)} · {g.purchasedAt.slice(0, 10)} 구매
              </span>
            </p>
            {fitFeedback && (
              <span className="flex shrink-0 gap-1.5" role="group" aria-label={`${garmentLabel(g)} 핏 표시`}>
                {FIT_FEEDBACK_CHOICES.map((c) => (
                  <button key={c.value} type="button" aria-pressed={g.fitFeedback === c.value}
                          onClick={() => mark(g, c.value)}
                          className="cursor-pointer rounded-md border border-hairline bg-white px-3 py-1.5 text-small aria-pressed:border-[1.5px] aria-pressed:border-brand aria-pressed:font-bold aria-pressed:text-brand">
                    {c.label}
                  </button>
                ))}
              </span>
            )}
          </li>
        ))}
      </ul>
      {error && (
        <p className="mt-2 text-caption text-danger" role="alert">
          {error}
        </p>
      )}
    </>
  );
}
