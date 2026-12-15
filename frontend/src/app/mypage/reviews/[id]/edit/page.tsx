import { notFound } from 'next/navigation';
import DeleteReviewButton from '@/components/review/DeleteReviewButton';
import ReviewForm from '@/components/review/ReviewForm';
import { MyPageHeading, MyPageLayout } from '@/components/mypage/MyPageLayout';
import { requireMember } from '@/lib/auth';
import { HIDDEN_NOTICE, type Review } from '@/lib/review';
import { ApiError, reviewApi } from '@/lib/server-api';
import { buttonClass } from '@/components/ui/Button';

/** 후기 수정. 피그마 Review Write(40:5780)와 같은 모양에 삭제 버튼이 더 있다. */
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
      <MyPageLayout active="reviews">
        <MyPageHeading label="REVIEW" title="후기 수정" />
        <div className="flex w-[640px] flex-col gap-7">
          <div className="flex flex-col gap-2 border-y border-hairline py-4">
            <p className="text-body font-bold">{label}</p>
            <p className="text-small text-muted">{HIDDEN_NOTICE}</p>
          </div>
          <div>
            <DeleteReviewButton reviewId={review.id} after={`/mypage/orders/${review.orderId}`}
                                className={buttonClass('outline', 'w-60')} />
          </div>
        </div>
      </MyPageLayout>
    );
  }
  return (
    <MyPageLayout active="reviews">
      <MyPageHeading label="REVIEW" title="후기 수정" />
      <ReviewForm orderId={review.orderId} label={label} initial={review} />
    </MyPageLayout>
  );
}
