'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { redirectToLoginIfExpired, request } from '@/lib/client-api';
import {
  cardTexts,
  differenceText,
  highlightedSizes,
  limitNotes,
  summaryText,
  thighNotes,
  usesUsualSizeOnly,
  type FitPreference,
  type Recommendation,
  type ReferenceGarment,
} from '@/lib/size';
import type { CategoryCode, Member, ProductDetail } from '@/lib/types';
import GarmentChecklist from './GarmentChecklist';
import SizeLadder from './SizeLadder';

type Props = {
  productId: number;
  category: CategoryCode;
  subType: string;
  sizeChart: ProductDetail['sizeChart'];
};
type State =
  | { kind: 'loading' }
  | { kind: 'error' }
  | {
      kind: 'ok';
      rec: Recommendation;
      garments: ReferenceGarment[];
      crossGarments: ReferenceGarment[];
      memberName: string | null;
    };

/**
 * 상품 상세의 사이즈 추천 카드. 브라우저에서 따로 불러오므로 size가 내려가도 상품 화면은 그대로 뜬다.
 * 기준 옷이나 선호를 바꾸면 다시 불러와 서버가 새로 계산한 결과를 보여 준다.
 * 같은 카테고리의 기준 옷 목록도 함께 불러온다. 모두 뺀 사람을 알아보고, 한계 문구를 고르는 데 쓴다.
 * 목록을 불러오지 못해도 추천은 그대로 보여 준다.
 * 아우터는 상의 기준 옷 목록도 불러온다([바꾸기]와 모두 뺐는지 판단). 회원 이름을 불러오지 못하면 이름 없이 말한다.
 */
export default function SizeRecommendation({ productId, category, subType, sizeChart }: Props) {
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
      if (!result.ok) {
        setState({ kind: 'error' });
        return;
      }
      let garments: ReferenceGarment[] = [];
      let crossGarments: ReferenceGarment[] = [];
      let memberName: string | null = null;
      if (result.data.status !== 'LOGIN_REQUIRED') {
        const [list, crossList, me] = await Promise.all([
          request<ReferenceGarment[]>('GET', `/api/sizes/garments?category=${category}`),
          category === 'OUTER'
            ? request<ReferenceGarment[]>('GET', '/api/sizes/garments?category=TOP')
            : Promise.resolve(null),
          request<Member>('GET', '/api/members/me'),
        ]);
        if (stopped) {
          return;
        }
        garments = list.ok ? list.data : [];
        crossGarments = crossList?.ok ? crossList.data : [];
        memberName = me.ok ? me.data.name : null;
      }
      setState({ kind: 'ok', rec: result.data, garments, crossGarments, memberName });
    }
    load();
    return () => {
      stopped = true;
    };
  }, [productId, category, version]);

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
    const { rec, garments, crossGarments, memberName } = state;
    if (rec.status === 'LOGIN_REQUIRED') {
      return (
        <p>
          <Link href={`/login?redirect=${encodeURIComponent(here)}`}>로그인하면 추천</Link>
        </p>
      );
    }

    const texts = cardTexts(rec, garments.length + crossGarments.length > 0, memberName);
    const changeButton = texts.changeButton && (
      <button type="button" className="link-button" aria-expanded={changing} onClick={() => setChanging((c) => !c)}>
        바꾸기
      </button>
    );

    if (rec.status === 'NO_DATA') {
      return (
        <>
          <p>
            {texts.noData} {changeButton}
          </p>
          {texts.profileLink && (
            <p>
              <Link href={`/onboarding/size?next=${encodeURIComponent(here)}`}>평소 사이즈 입력하기</Link>
            </p>
          )}
        </>
      );
    }

    const highlighted = highlightedSizes(rec);
    const thighs = usesUsualSizeOnly(rec) && category === 'BOTTOM' ? thighNotes(highlighted, sizeChart.sizes) : [];
    const notes = limitNotes(rec, {
      category,
      productSubType: subType,
      includedSubTypes: garments.filter((g) => g.included).map((g) => g.subType),
    });

    return (
      <>
        <p className="headline">
          <strong>{texts.headline}</strong>
          {texts.basis && ` · ${texts.basis}`} {changeButton}
        </p>
        {texts.crossCategoryNote && <p className="muted size-limit">{texts.crossCategoryNote}</p>}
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
        {rec.ladder && <SizeLadder ladder={rec.ladder} highlighted={highlighted} category={category} />}
        {texts.differenceIntro && (
          <>
            <p className="muted">{texts.differenceIntro}</p>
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
        {texts.missing && <p className="muted">{texts.missing}</p>}
        {notes.map((n) => (
          <p key={n} className="muted size-limit">
            {n}
          </p>
        ))}
      </>
    );
  }

  const rec = state.kind === 'ok' ? state.rec : null;
  const texts =
    state.kind === 'ok'
      ? cardTexts(state.rec, state.garments.length + state.crossGarments.length > 0, state.memberName)
      : null;

  return (
    <section className="size-card" aria-label="사이즈 추천">
      <h2>사이즈 추천</h2>
      {body()}
      {actionError && (
        <p className="form-error" role="alert">
          {actionError}
        </p>
      )}
      {changing && rec && texts?.changeButton && (
        <div className="size-change">
          {texts.summary && rec.summary && (
            <p className="muted">
              {summaryText(rec.summary)}
              {rec.summary.closestGarmentName && ` · 가장 가까운 옷: ${rec.summary.closestGarmentName}`}
            </p>
          )}
          <p className="muted">체크를 해제한 옷은 추천에 쓰지 않습니다. 바꾸면 바로 다시 계산합니다.</p>
          {category === 'OUTER' ? (
            <>
              <h3>아우터</h3>
              <GarmentChecklist category="OUTER" onChanged={reload} />
              <h3>상의</h3>
              <p className="muted">상의를 빼면 상의 추천에서도 빠집니다</p>
              <GarmentChecklist category="TOP" onChanged={reload} />
            </>
          ) : (
            <GarmentChecklist category={category} onChanged={reload} />
          )}
        </div>
      )}
    </section>
  );
}
