import { Fragment } from 'react';
import Notice from '@/components/browse/Notice';
import PageTitle from '@/components/browse/PageTitle';
import ProductCard from '@/components/ProductCard';
import { EmptyState } from '@/components/ui/EmptyState';
import { RulerDivider } from '@/components/ui/RulerDivider';
import { SectionHeader } from '@/components/ui/SectionHeader';
import { currentMember } from '@/lib/auth';
import { PICKS_DESCRIPTION, picksGuide, ratingText, RETRY_TEXT, sectionTitle, type Picks } from '@/lib/ranking';
import { ApiError, rankingApi } from '@/lib/server-api';

export default async function PicksPage() {
  const member = await currentMember();
  // 쿠키를 그대로 넘기므로 로그인 상태면 ranking이 개인화한다. 503이면 안내만 보인다
  let picks: Picks | null = null;
  try {
    picks = await rankingApi<Picks>('/api/rankings/picks');
  } catch (e) {
    if (!(e instanceof ApiError && e.status === 503)) {
      throw e;
    }
  }
  const guide = picks ? picksGuide(picks.personalized, member !== null) : null;

  return (
    <main>
      <div className="flex flex-col gap-3">
        <PageTitle label="PICKS" title="이건 어때요?" subtitle={PICKS_DESCRIPTION} />
        {guide && <p className="text-small font-bold text-brand">{guide}</p>}
      </div>

      {picks === null ? (
        <Notice>{RETRY_TEXT}</Notice>
      ) : picks.sections.length === 0 ? (
        <EmptyState illustration="heart-tape" message="아직 보여 드릴 상품이 없어요." />
      ) : (
        <div className="flex flex-col gap-12 pt-12">
          {picks.sections.map((s, i) => (
            <Fragment key={s.subType}>
              {i > 0 && <RulerDivider />}
              <section aria-label={sectionTitle(s)} className="flex flex-col gap-6">
                <SectionHeader label={s.category} title={sectionTitle(s)} />
                <ul className="grid grid-cols-5 gap-x-[15px] gap-y-10">
                  {s.items.map((item) => (
                    <ProductCard
                      key={item.product.id}
                      product={item.product}
                      isNew={item.isNew}
                      rating={ratingText(item.averageRating, item.reviewCount)}
                    />
                  ))}
                </ul>
              </section>
            </Fragment>
          ))}
        </div>
      )}
    </main>
  );
}
