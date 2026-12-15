'use client';

import { useState } from 'react';
import { fitText, reviewDate, stars, type Review } from '@/lib/review';
import { buttonClass } from '@/components/ui/Button';

/** 설계서 7장의 카드. 사진을 누르면 크게 본다. */
export default function ReviewCard({ review }: { review: Review }) {
  const [opened, setOpened] = useState<string | null>(null);
  const fit = fitText(review.fit);
  return (
    <article className="review-card" aria-label={`${review.authorName} 후기`}>
      <p className="review-meta">
        <strong>{review.authorName}</strong> <span className="muted">{reviewDate(review.createdAt)}</span>
        {review.edited && <span className="muted"> (수정됨)</span>}
      </p>
      <p aria-label={`별점 ${review.rating}점`}>
        <span className="review-stars">{stars(review.rating)}</span> {review.rating}
      </p>
      <dl className="review-info">
        <dt>구매옵션</dt>
        <dd>{review.sizeLabel}</dd>
        {fit && (
          <>
            <dt>핏</dt>
            <dd>{fit}</dd>
          </>
        )}
      </dl>
      {review.photos.length > 0 && (
        <ul className="review-photos" aria-label="후기 사진">
          {review.photos.map((p, i) => (
            <li key={p.objectKey}>
              <button type="button" onClick={() => setOpened(p.url)} aria-label={`사진 ${i + 1} 크게 보기`}>
                <img src={p.url} alt="" />
              </button>
            </li>
          ))}
        </ul>
      )}
      <p className="review-content">{review.content}</p>
      {opened && (
        <div className="lightbox" role="dialog" aria-label="사진 크게 보기" onClick={() => setOpened(null)}>
          <img src={opened} alt="" />
          <button type="button" className={buttonClass('outline')} onClick={() => setOpened(null)}>
            닫기
          </button>
        </div>
      )}
    </article>
  );
}
