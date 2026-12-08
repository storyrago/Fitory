'use client';

import { useEffect, useState } from 'react';
import { redirectToLoginIfExpired, request } from '@/lib/client-api';
import { categoryLabel, fitLabel, garmentLabel, type ReferenceGarment } from '@/lib/size';
import type { CategoryCode } from '@/lib/types';

type Props = { category: CategoryCode; onChanged?: () => void };

/** 같은 카테고리의 기준 옷. 체크를 해제한 옷은 추천에 쓰지 않는다. 모두 취소된 옷은 size가 목록에서 빼고 준다. */
export default function GarmentChecklist({ category, onChanged }: Props) {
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
    setGarments((prev) => prev?.map((g) => (g.id === result.data.id ? result.data : g)) ?? null);
    onChanged?.();
  }

  if (garments === null) {
    return error ? (
      <p className="form-error" role="alert">
        {error}
      </p>
    ) : (
      <p className="muted">불러오는 중입니다.</p>
    );
  }
  if (garments.length === 0) {
    return <p className="muted">{categoryLabel(category)} 구매 기록이 없습니다.</p>;
  }
  return (
    <>
      <ul className="garment-list" aria-label={`${categoryLabel(category)} 기준 옷`}>
        {garments.map((g) => (
          <li key={g.id}>
            <label>
              <input type="checkbox" id={`garment-${g.id}`} checked={g.included}
                     onChange={(e) => toggle(g, e.target.checked)} />
              {garmentLabel(g)}
            </label>
            <span className="muted">
              {' '}
              · {fitLabel(category, g.fit)} · {g.purchasedAt.slice(0, 10)} 구매
            </span>
          </li>
        ))}
      </ul>
      {error && (
        <p className="form-error" role="alert">
          {error}
        </p>
      )}
    </>
  );
}
