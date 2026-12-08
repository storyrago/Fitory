'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { redirectToLoginIfExpired, request } from '@/lib/client-api';
import {
  basisText,
  differenceText,
  headline,
  highlightedSizes,
  itemLabel,
  noDataText,
  showsChangeButton,
  summaryText,
  thighNotes,
  type FitPreference,
  type Recommendation,
} from '@/lib/size';
import type { CategoryCode, ProductDetail } from '@/lib/types';
import GarmentChecklist from './GarmentChecklist';
import SizeLadder from './SizeLadder';

type Props = { productId: number; category: CategoryCode; sizeChart: ProductDetail['sizeChart'] };
type State = { kind: 'loading' } | { kind: 'error' } | { kind: 'ok'; rec: Recommendation };

/**
 * 상품 상세의 사이즈 추천 카드. 브라우저에서 따로 불러오므로 size가 내려가도 상품 화면은 그대로 뜬다(설계서 9장).
 * 기준 옷이나 선호를 바꾸면 다시 불러와 서버가 새로 계산한 결과를 보여 준다.
 */
export default function SizeRecommendation({ productId, category, sizeChart }: Props) {
  const [state, setState] = useState<State>({ kind: 'loading' });
  const [version, setVersion] = useState(0);
  const [changing, setChanging] = useState(false);
  const [actionError, setActionError] = useState('');

  useEffect(() => {
    let stopped = false;
    async function load() {
      const result = await request<Recommendation>('GET', `/api/sizes/recommendations?productId=${productId}`);
      if (stopped) {
        return;
      }
      setState(result.ok ? { kind: 'ok', rec: result.data } : { kind: 'error' });
    }
    load();
    return () => {
      stopped = true;
    };
  }, [productId, version]);

  function reload() {
    setVersion((v) => v + 1);
  }

  async function choose(preference: FitPreference) {
    const result = await request('PUT', `/api/sizes/preferences/${category}`, { preference });
    if (redirectToLoginIfExpired(result)) {
      return;
    }
    if (!result.ok) {
      setActionError(result.error.message);
      return;
    }
    setActionError('');
    reload();
  }

  const here = `/products/${productId}`;

  function body() {
    if (state.kind === 'loading') {
      return <p className="muted">추천을 계산하고 있습니다.</p>;
    }
    if (state.kind === 'error') {
      return <p role="status">추천을 불러오지 못했습니다</p>;
    }
    const rec = state.rec;
    if (rec.status === 'LOGIN_REQUIRED') {
      return (
        <p>
          <Link href={`/login?redirect=${encodeURIComponent(here)}`}>로그인하면 추천</Link>
        </p>
      );
    }

    const changeButton = showsChangeButton(rec) && (
      <button type="button" className="link-button" aria-expanded={changing} onClick={() => setChanging((c) => !c)}>
        바꾸기
      </button>
    );

    if (rec.status === 'NO_DATA') {
      return (
        <>
          <p>
            {noDataText(rec.noDataReason)} {changeButton}
          </p>
          {rec.noDataReason === 'NO_PROFILE' && (
            <p>
              <Link href={`/onboarding/size?next=${encodeURIComponent(here)}`}>평소 사이즈 입력하기</Link>
            </p>
          )}
        </>
      );
    }

    const basis = basisText(rec, category);
    const highlighted = highlightedSizes(rec);
    const usualOnly = rec.basis !== null && rec.basis.garmentCount === 0 && rec.basis.usesUsualSize;
    const thighs = usualOnly && category === 'BOTTOM' ? thighNotes(highlighted, sizeChart.sizes) : [];
    const missing = rec.missingItems ?? [];

    return (
      <>
        <p className="headline">
          <strong>{headline(rec)}</strong>
          {basis && ` · ${basis}`} {changeButton}
        </p>
        {rec.status === 'CLOSE' && (
          <div className="choices" role="group" aria-label="근소할 때 고르기">
            <button type="button" aria-pressed={rec.preference === 'SNUG'} onClick={() => choose('SNUG')}>
              딱 맞게 {rec.sizes[0]}
            </button>
            <button type="button" aria-pressed={rec.preference === 'ROOMY'} onClick={() => choose('ROOMY')}>
              넉넉하게 {rec.sizes[1]}
            </button>
          </div>
        )}
        {rec.ladder && <SizeLadder ladder={rec.ladder} highlighted={highlighted} />}
        {rec.status === 'SINGLE_SIZE' && (rec.differences ?? []).length > 0 && (
          <>
            <p className="muted">이 상품이 구매한 옷보다</p>
            <ul className="differences">
              {rec.differences.map((d) => (
                <li key={d.item}>{differenceText(d)}</li>
              ))}
            </ul>
          </>
        )}
        {thighs.map((t) => (
          <p key={t} className="muted">
            {t}
          </p>
        ))}
        {missing.length > 0 && (
          <p className="muted">비교하지 못한 항목: {missing.map(itemLabel).join(', ')}</p>
        )}
      </>
    );
  }

  const rec = state.kind === 'ok' ? state.rec : null;

  return (
    <section className="size-card" aria-label="사이즈 추천">
      <h2>사이즈 추천</h2>
      {body()}
      {actionError && (
        <p className="form-error" role="alert">
          {actionError}
        </p>
      )}
      {changing && rec && showsChangeButton(rec) && (
        <div className="size-change">
          {rec.summary && (
            <p className="muted">
              {summaryText(rec.summary)}
              {rec.summary.closestGarmentName && ` · 가장 가까운 옷: ${rec.summary.closestGarmentName}`}
            </p>
          )}
          <p className="muted">체크를 해제한 옷은 추천에 쓰지 않습니다. 바꾸면 바로 다시 계산합니다.</p>
          <GarmentChecklist category={category} onChanged={reload} />
        </div>
      )}
    </section>
  );
}
