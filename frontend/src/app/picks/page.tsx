import ProductCard from '@/components/ProductCard';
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
      <h1>이건 어때요?</h1>
      <p className="description">{PICKS_DESCRIPTION}</p>
      {guide && <p className="guide">{guide}</p>}

      {picks === null ? (
        <p className="notice">{RETRY_TEXT}</p>
      ) : picks.sections.length === 0 ? (
        <p className="notice">아직 보여 드릴 상품이 없어요.</p>
      ) : (
        picks.sections.map((s) => (
          <section key={s.subType} aria-labelledby={`picks-${s.subType}`}>
            <h2 id={`picks-${s.subType}`}>{sectionTitle(s)}</h2>
            <ul className="grid">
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
        ))
      )}
    </main>
  );
}
