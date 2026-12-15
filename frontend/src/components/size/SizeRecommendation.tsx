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

const NOTE = 'text-caption opacity-80';
const LINK = 'font-bold underline underline-offset-4';

function choiceClass(pressed: boolean): string {
  return [
    'h-9 cursor-pointer rounded-full px-4 text-small font-bold',
    pressed ? 'bg-lime text-brand' : 'border border-white text-white',
  ].join(' ');
}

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
      return <p className={NOTE}>추천을 계산하고 있습니다.</p>;
    }
    if (state.kind === 'error') {
      return (
        <p role="status" className="text-caption text-muted">
          추천을 불러오지 못했습니다
        </p>
      );
    }
    const { rec, garments, crossGarments, memberName } = state;
    if (rec.status === 'LOGIN_REQUIRED') {
      return (
        <p className="text-small">
          <Link href={`/login?redirect=${encodeURIComponent(here)}`} className={LINK}>
            로그인하면 추천
          </Link>
        </p>
      );
    }

    const texts = cardTexts(rec, garments.length + crossGarments.length > 0, memberName);

    if (rec.status === 'NO_DATA') {
      return (
        <>
          <p className="text-small">{texts.noData}</p>
          {texts.profileLink && (
            <p className="text-small">
              <Link href={`/onboarding/size?next=${encodeURIComponent(here)}`} className={LINK}>
                평소 사이즈 입력하기
              </Link>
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
        <p className="headline flex flex-col items-start gap-3">
          <strong className="rounded-full bg-lime px-[18px] py-1.5 text-[26px] font-black tracking-[-0.5px] text-brand">
            {texts.headline}
          </strong>
          {texts.basis && <span className="text-small">{texts.basis}</span>}
        </p>
        {texts.crossCategoryNote && <p className={`${NOTE} size-limit`}>{texts.crossCategoryNote}</p>}
        {rec.status === 'CLOSE' && (
          <div className="choices flex gap-2" role="group" aria-label="근소할 때 고르기">
            <button type="button" className={choiceClass(rec.preference === 'SNUG')} aria-pressed={rec.preference === 'SNUG'} onClick={() => choose('SNUG')}>
              딱 맞게 {rec.sizes[0]}
            </button>
            <button type="button" className={choiceClass(rec.preference === 'ROOMY')} aria-pressed={rec.preference === 'ROOMY'} onClick={() => choose('ROOMY')}>
              넉넉하게 {rec.sizes[1]}
            </button>
          </div>
        )}
        {rec.ladder && <SizeLadder ladder={rec.ladder} highlighted={highlighted} category={category} />}
        {texts.differenceIntro && (
          <>
            <p className={NOTE}>{texts.differenceIntro}</p>
            <ul className="differences flex flex-col gap-2 text-caption opacity-92">
              {rec.differences.map((d) => (
                <li key={d.item}>{differenceText(d)}</li>
              ))}
            </ul>
          </>
        )}
        {thighs.map((t) => (
          <p key={t} className={NOTE}>
            {t}
          </p>
        ))}
        {texts.missing && <p className={NOTE}>{texts.missing}</p>}
        {notes.map((n) => (
          <p key={n} className={`${NOTE} size-limit`}>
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
    <section
      className={[
        'size-card flex flex-col gap-3 rounded-2xl px-6',
        // 피그마 일부 오류(40:10072): 불러오지 못하면 회색 상자에 안내만 가운데 둔다
        state.kind === 'error' ? 'items-center bg-surface py-12 text-ink' : 'bg-brand py-[22px] text-white',
      ].join(' ')}
      aria-label="사이즈 추천"
    >
      <div className={state.kind === 'error' ? 'sr-only' : 'flex items-center justify-between'}>
        <h2 className="text-small font-bold">사이즈 추천</h2>
        {rec?.status !== 'LOGIN_REQUIRED' && texts?.changeButton && (
          <button
            type="button"
            className="link-button inline-flex cursor-pointer items-center gap-0.5 text-caption"
            aria-expanded={changing}
            onClick={() => setChanging((c) => !c)}
          >
            바꾸기
            {/* eslint-disable-next-line @next/next/no-img-element -- 피그마 아이콘(icon/chevron-right) */}
            <img src="/icons/chevron-right-white.svg" alt="" width={12} height={12} />
          </button>
        )}
      </div>
      {body()}
      {actionError && (
        <p className="form-error rounded-md bg-white px-3 py-2 text-caption text-danger" role="alert">
          {actionError}
        </p>
      )}
      {changing && rec && texts?.changeButton && (
        <div className="size-change flex flex-col gap-2 rounded-md bg-white p-4 text-small text-ink">
          {texts.summary && rec.summary && (
            <p className="text-caption text-muted">
              {summaryText(rec.summary)}
              {rec.summary.closestGarmentName && ` · 가장 가까운 옷: ${rec.summary.closestGarmentName}`}
            </p>
          )}
          <p className="text-caption text-muted">체크를 해제한 옷은 추천에 쓰지 않습니다. 바꾸면 바로 다시 계산합니다.</p>
          {category === 'OUTER' ? (
            <>
              <h3 className="font-bold">아우터</h3>
              <GarmentChecklist category="OUTER" onChanged={reload} />
              <h3 className="font-bold">상의</h3>
              <p className="text-caption text-muted">상의를 빼면 상의 추천에서도 빠집니다</p>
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
