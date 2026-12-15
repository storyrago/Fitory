import Link from 'next/link';
import DeleteReviewButton from '@/components/review/DeleteReviewButton';
import ReviewCard from '@/components/review/ReviewCard';
import { requireMember } from '@/lib/auth';
import { HIDDEN_NOTICE, RETRY_TEXT, type ReviewPage } from '@/lib/review';
import { reviewApi } from '@/lib/server-api';
import { buttonClass } from '@/components/ui/Button';

/** 내 후기. review가 응답하지 않으면 마이페이지의 다른 화면은 그대로 두고 이 화면에서만 안내한다. */
export default async function MyReviewsPage({ searchParams }: { searchParams: Promise<{ page?: string }> }) {
  const { page: pageValue } = await searchParams;
  const page = /^\d{1,6}$/.test(pageValue ?? '') && Number(pageValue) >= 1 ? Number(pageValue) : 1;
  await requireMember(`/mypage/reviews?page=${page}`);
  let result: ReviewPage;
  try {
    result = await reviewApi<ReviewPage>(`/api/reviews/me?page=${page}`);
  } catch {
    return (
      <main>
        <h1>내 후기</h1>
        <p>후기를 불러오지 못했어요. {RETRY_TEXT}</p>
      </main>
    );
  }
  return (
    <main>
      <h1>내 후기</h1>
      {result.items.length === 0 && <p>아직 쓴 후기가 없어요</p>}
      <ul className="address-list" aria-label="내 후기">
        {result.items.map((r) => (
          <li key={r.id}>
            <p>
              <Link href={`/products/${r.productId}`}>
                {r.brandName} {r.productName}
              </Link>
            </p>
            {r.hidden && <p className="stopped">{HIDDEN_NOTICE}</p>}
            <ReviewCard review={r} />
            <div className="actions">
              {!r.hidden && (
                <Link className={buttonClass('outline')} href={`/mypage/reviews/${r.id}/edit`}>
                  수정
                </Link>
              )}
              <DeleteReviewButton reviewId={r.id} after={`/mypage/reviews?page=${page}`} />
            </div>
          </li>
        ))}
      </ul>
      {result.totalPages > 1 && (
        <nav className="pagination" aria-label="페이지">
          {Array.from({ length: result.totalPages }, (_, i) => i + 1).map((p) =>
            p === result.page ? (
              <strong key={p}>{p}</strong>
            ) : (
              <Link key={p} href={`/mypage/reviews?page=${p}`}>
                {p}
              </Link>
            ),
          )}
        </nav>
      )}
    </main>
  );
}
