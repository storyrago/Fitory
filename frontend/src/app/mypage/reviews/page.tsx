import Link from 'next/link';
import DeleteReviewButton from '@/components/review/DeleteReviewButton';
import ReviewCard from '@/components/review/ReviewCard';
import { MyPageHeading, MyPageLayout } from '@/components/mypage/MyPageLayout';
import { SMALL_BUTTON } from '@/components/mypage/small-button';
import { EmptyState } from '@/components/ui/EmptyState';
import { requireMember } from '@/lib/auth';
import { HIDDEN_NOTICE, RETRY_TEXT, type ReviewPage } from '@/lib/review';
import { reviewApi } from '@/lib/server-api';

/**
 * 내 후기(피그마 My Reviews 40:4628, 빈 상태 40:12494).
 * review가 응답하지 않으면 마이페이지의 다른 화면은 그대로 두고 이 화면에서만 안내한다.
 */
export default async function MyReviewsPage({ searchParams }: { searchParams: Promise<{ page?: string }> }) {
  const { page: pageValue } = await searchParams;
  const page = /^\d{1,6}$/.test(pageValue ?? '') && Number(pageValue) >= 1 ? Number(pageValue) : 1;
  await requireMember(`/mypage/reviews?page=${page}`);
  let result: ReviewPage;
  try {
    result = await reviewApi<ReviewPage>(`/api/reviews/me?page=${page}`);
  } catch {
    return (
      <MyPageLayout active="reviews">
        <MyPageHeading label="REVIEW" title="내 후기" />
        <p className="text-small text-muted">후기를 불러오지 못했어요. {RETRY_TEXT}</p>
      </MyPageLayout>
    );
  }
  return (
    <MyPageLayout active="reviews">
      <MyPageHeading label="REVIEW" title="내 후기" />
      {result.items.length === 0 ? (
        <EmptyState illustration="star" message="아직 쓴 후기가 없어요" />
      ) : (
        <ul aria-label="내 후기">
          {result.items.map((r) => (
            <li key={r.id} className="flex flex-col gap-3 border-b border-hairline py-7">
              <p>
                <Link href={`/products/${r.productId}`} className="text-body font-bold hover:underline">
                  {r.brandName} {r.productName}
                </Link>
              </p>
              {r.hidden && <p className="text-small text-muted">{HIDDEN_NOTICE}</p>}
              <ReviewCard review={r} />
              <div className="flex gap-2">
                {!r.hidden && (
                  <Link className={SMALL_BUTTON} href={`/mypage/reviews/${r.id}/edit`}>
                    수정
                  </Link>
                )}
                <DeleteReviewButton reviewId={r.id} after={`/mypage/reviews?page=${page}`} className={SMALL_BUTTON} />
              </div>
            </li>
          ))}
        </ul>
      )}
      {result.totalPages > 1 && (
        <nav className="flex justify-center gap-4 text-small" aria-label="페이지">
          {Array.from({ length: result.totalPages }, (_, i) => i + 1).map((p) =>
            p === result.page ? (
              <strong key={p} className="font-bold text-brand">
                {p}
              </strong>
            ) : (
              <Link key={p} href={`/mypage/reviews?page=${p}`} className="text-muted hover:text-brand">
                {p}
              </Link>
            ),
          )}
        </nav>
      )}
    </MyPageLayout>
  );
}
