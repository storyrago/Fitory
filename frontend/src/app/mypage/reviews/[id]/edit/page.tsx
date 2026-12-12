import { notFound } from 'next/navigation';
import DeleteReviewButton from '@/components/review/DeleteReviewButton';
import ReviewForm from '@/components/review/ReviewForm';
import { requireMember } from '@/lib/auth';
import { HIDDEN_NOTICE, type Review } from '@/lib/review';
import { ApiError, reviewApi } from '@/lib/server-api';

export default async function EditReviewPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^\d{1,18}$/.test(id)) {
    notFound();
  }
  await requireMember(`/mypage/reviews/${id}/edit`);
  let review: Review;
  try {
    review = await reviewApi<Review>(`/api/reviews/${id}`);
  } catch (e) {
    if (e instanceof ApiError && e.status === 404) {
      notFound();
    }
    throw e;
  }
  const label = `${review.brandName} ${review.productName} / ${review.sizeLabel}`;
  if (review.hidden) {
    return (
      <main>
        <h1>후기 수정</h1>
        <p>{label}</p>
        <p>{HIDDEN_NOTICE}</p>
        <DeleteReviewButton reviewId={review.id} after={`/mypage/orders/${review.orderId}`} />
      </main>
    );
  }
  return (
    <main>
      <h1>후기 수정</h1>
      <ReviewForm orderId={review.orderId} label={label} initial={review} />
    </main>
  );
}
