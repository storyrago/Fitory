'use client';

import { useState } from 'react';
import { fitText, reviewDate, stars, type Review } from '@/lib/review';
import { buttonClass } from '@/components/ui/Button';

/** 설계서 7장의 카드. 사진을 누르면 크게 본다. */
export default function ReviewCard({ review }: { review: Review }) {
  const [opened, setOpened] = useState<string | null>(null);
  const fit = fitText(review.fit);
  return (
    <article
      className="review-card flex flex-col gap-2.5 border-t border-hairline py-5"
      aria-label={`${review.authorName} 후기`}
    >
      <div className="flex items-center gap-2 text-caption">
        <p aria-label={`별점 ${review.rating}점`}>
          <span className="review-stars text-ink">{stars(review.rating)}</span>{' '}
          <span className="sr-only">{review.rating}</span>
        </p>
        <p className="review-meta text-muted">
          <strong className="font-normal">{review.authorName}</strong>{' '}
          <span className="text-subtle">{reviewDate(review.createdAt)}</span>
          {review.edited && <span className="text-subtle"> (수정됨)</span>}
        </p>
      </div>
      {review.photos.length > 0 && (
        <ul className="review-photos flex gap-2" aria-label="후기 사진">
          {review.photos.map((p, i) => (
            <li key={p.objectKey}>
              <button
                type="button"
                className="block size-[88px] cursor-pointer overflow-hidden rounded-md bg-surface"
                onClick={() => setOpened(p.url)}
                aria-label={`사진 ${i + 1} 크게 보기`}
              >
                <img src={p.url} alt="" className="h-full w-full object-cover" />
              </button>
            </li>
          ))}
        </ul>
      )}
      <dl className="review-info flex gap-1 text-caption text-subtle">
        <dt>구매옵션</dt>
        <dd>{review.sizeLabel}</dd>
        {fit && (
          <>
            <dt className="before:mr-1 before:content-['·']">핏</dt>
            <dd>{fit}</dd>
          </>
        )}
      </dl>
      <p className="review-content text-small whitespace-pre-line">{review.content}</p>
      {opened && (
        <div
          className="lightbox fixed inset-0 z-50 flex flex-col items-center justify-center gap-4 bg-black/70"
          role="dialog"
          aria-label="사진 크게 보기"
          onClick={() => setOpened(null)}
        >
          <img src={opened} alt="" className="max-h-[80vh] max-w-[80vw] rounded-md" />
          <button type="button" className={buttonClass('outline')} onClick={() => setOpened(null)}>
            닫기
          </button>
        </div>
      )}
    </article>
  );
}
