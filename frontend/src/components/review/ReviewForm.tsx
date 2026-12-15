'use client';

import { useRouter } from 'next/navigation';
import { useEffect, useRef, useState } from 'react';
import { fieldErrors, redirectToLoginIfExpired, request } from '@/lib/client-api';
import {
  contentCount,
  CONTENT_MAX,
  MAX_PHOTOS,
  photoFileError,
  reviewErrorText,
  reviewFormErrors,
  UPLOAD_FAILED_TEXT,
  type PhotoUploadStart,
  type Review,
} from '@/lib/review';
import { uploadPhotos, type PhotoItem, type UploadDeps } from '@/lib/review-upload';
import { FIT_FEEDBACK_CHOICES, nextFitFeedback, type FitFeedback } from '@/lib/size';
import DeleteReviewButton from './DeleteReviewButton';
import { buttonClass } from '@/components/ui/Button';

type Props = {
  orderId: number;
  /** "브랜드 상품명 / 사이즈" */
  label: string;
  /** 쓰기일 때 */
  orderLineId?: number;
  /** 고치기일 때 */
  initial?: Review;
};

const browserDeps: UploadDeps = {
  start: (contentType, size) => request<PhotoUploadStart>('POST', '/api/reviews/photo-uploads', { contentType, size }),
  async put(url, file) {
    try {
      const res = await fetch(url, { method: 'PUT', headers: { 'Content-Type': file.type }, body: file });
      return res.ok;
    } catch {
      return false;
    }
  },
};

let nextPhotoId = 0;

/**
 * 별점, 글, 핏, 사진 3장까지. 사진은 [저장]을 누를 때 올린다(설계서 6.2).
 * 사진을 하나라도 못 올리면 후기를 저장하지 않고, 고른 사진은 화면에 그대로 둔다.
 */
export default function ReviewForm({ orderId, label, orderLineId, initial }: Props) {
  const router = useRouter();
  const [rating, setRating] = useState(initial?.rating ?? 0);
  const [content, setContent] = useState(initial?.content ?? '');
  const [fit, setFit] = useState<FitFeedback | null>(initial?.fit ?? null);
  const [photos, setPhotos] = useState<PhotoItem[]>(
    () => initial?.photos.map((p) => ({ id: p.objectKey, url: p.url, objectKey: p.objectKey, file: null })) ?? [],
  );
  const [phase, setPhase] = useState<'idle' | 'uploading' | 'saving'>('idle');
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState('');
  const fileInput = useRef<HTMLInputElement>(null);
  const blobUrls = useRef<string[]>([]);

  useEffect(() => () => blobUrls.current.forEach((u) => URL.revokeObjectURL(u)), []);

  function addFiles(files: FileList | null) {
    if (!files) {
      return;
    }
    const added: PhotoItem[] = [];
    let error = '';
    for (const file of Array.from(files)) {
      if (photos.length + added.length >= MAX_PHOTOS) {
        error = `사진은 ${MAX_PHOTOS}장까지 올릴 수 있어요.`;
        break;
      }
      const fileError = photoFileError(file);
      if (fileError) {
        error = fileError;
        continue;
      }
      const url = URL.createObjectURL(file);
      blobUrls.current.push(url);
      nextPhotoId += 1;
      added.push({ id: `new-${nextPhotoId}`, url, objectKey: null, file });
    }
    setPhotos([...photos, ...added]);
    setErrors({ ...errors, photoKeys: error });
    if (fileInput.current) {
      fileInput.current.value = '';
    }
  }

  async function save() {
    const local = reviewFormErrors({ rating, content });
    setErrors(local);
    setFormError('');
    if (Object.keys(local).length > 0) {
      return;
    }
    setPhase('uploading');
    const upload = await uploadPhotos(photos, browserDeps);
    setPhotos(upload.items);
    if (!upload.ok) {
      setPhase('idle');
      if (upload.failure && redirectToLoginIfExpired({ ok: false, ...upload.failure })) {
        return;
      }
      setFormError(upload.failure?.status === 503 ? reviewErrorText(503, upload.failure.error) : UPLOAD_FAILED_TEXT);
      return;
    }
    setPhase('saving');
    const body = { rating, content, fit, photoKeys: upload.keys };
    const result = initial
      ? await request<Review>('PUT', `/api/reviews/${initial.id}`, body)
      : await request<Review>('POST', '/api/reviews', { ...body, orderLineId });
    if (redirectToLoginIfExpired(result)) {
      return;
    }
    if (!result.ok) {
      setPhase('idle');
      setErrors(fieldErrors(result.error));
      setFormError(reviewErrorText(result.status, result.error));
      return;
    }
    router.push(`/mypage/orders/${orderId}`);
    router.refresh();
  }

  const busy = phase !== 'idle';
  return (
    <form className="flex w-[640px] flex-col gap-7" onSubmit={(e) => { e.preventDefault(); save(); }}>
      <p className="border-y border-hairline py-4 text-body font-bold">{label}</p>

      <div className="flex flex-col gap-2">
        <span id="rating-label" className="text-small font-bold">별점</span>
        {/* 피그마는 별 다섯 개를 한 그림으로 내보내 버튼마다 나눌 수 없다. 같은 크기·색의 별 글자로 그린다 */}
        <span className="flex gap-2" role="group" aria-labelledby="rating-label">
          {[1, 2, 3, 4, 5].map((n) => (
            <button key={n} type="button" aria-label={`별점 ${n}점`} aria-pressed={rating === n}
                    className={[n <= rating ? 'on' : '', 'size-9 cursor-pointer text-[32px] leading-none text-brand'].join(' ')}
                    onClick={() => setRating(n)}>
              {n <= rating ? '★' : '☆'}
            </button>
          ))}
        </span>
        {errors.rating && <p className="text-caption text-danger">{errors.rating}</p>}
      </div>

      <div className="flex flex-col gap-2">
        <label htmlFor="review-content" className="text-small font-bold">후기</label>
        <textarea id="review-content" rows={6} value={content} maxLength={CONTENT_MAX + 200}
                  onChange={(e) => setContent(e.target.value)}
                  className="h-40 resize-none rounded-md border border-hairline bg-white px-4 pt-3.5 text-body focus:border-brand focus:outline-none" />
        <p className="text-caption text-muted">{contentCount(content)} / {CONTENT_MAX}</p>
        {errors.content && <p className="text-caption text-danger">{errors.content}</p>}
      </div>

      <div className="flex flex-col gap-2">
        <span id="fit-label" className="text-small font-bold">핏 (고르지 않아도 돼요)</span>
        <span className="flex gap-2" role="group" aria-labelledby="fit-label">
          {FIT_FEEDBACK_CHOICES.map((c) => (
            <button key={c.value} type="button" aria-pressed={fit === c.value}
                    onClick={() => setFit(nextFitFeedback(fit, c.value))}
                    className="cursor-pointer rounded-md border border-hairline bg-white px-[18px] py-2.5 text-small aria-pressed:border-[1.5px] aria-pressed:border-brand aria-pressed:font-bold aria-pressed:text-brand">
              {c.label}
            </button>
          ))}
        </span>
      </div>

      <div className="group flex flex-col gap-2">
        <label htmlFor="review-photos" className="text-small font-bold">
          사진 (최대 {MAX_PHOTOS}장, 한 장에 5MB까지)
        </label>
        <input id="review-photos" ref={fileInput} type="file" accept="image/jpeg,image/png,image/webp" multiple
               className="sr-only" disabled={busy || photos.length >= MAX_PHOTOS}
               onChange={(e) => addFiles(e.target.files)} />
        <div className="flex items-start gap-3">
          <ul className="flex gap-3" aria-label="고른 사진">
            {photos.map((p, i) => (
              <li key={p.id} className="flex flex-col items-center gap-1.5">
                <img src={p.url} alt={`사진 ${i + 1}`} className="size-24 rounded-md bg-surface object-cover" />
                <button type="button" className="cursor-pointer text-caption text-muted underline" disabled={busy}
                        onClick={() => setPhotos(photos.filter((x) => x.id !== p.id))}>
                  빼기
                </button>
              </li>
            ))}
          </ul>
          {photos.length < MAX_PHOTOS && (
            <label htmlFor="review-photos"
                   className={[
                     'flex size-24 items-center justify-center rounded-md border-[1.5px] border-dashed border-hairline',
                     'group-has-[input:focus-visible]:outline-2 group-has-[input:focus-visible]:outline-brand',
                     busy ? 'cursor-not-allowed opacity-40' : 'cursor-pointer',
                   ].join(' ')}>
              {/* eslint-disable-next-line @next/next/no-img-element -- 고정 크기 SVG라 최적화가 필요 없다 */}
              <img src="/icons/plus.svg" alt="" width={24} height={24} />
            </label>
          )}
        </div>
        {errors.photoKeys && <p className="text-caption text-danger">{errors.photoKeys}</p>}
      </div>

      {phase === 'uploading' && <p role="status" className="text-small text-muted">사진 올리는 중</p>}
      {formError && (
        <p className="text-caption text-danger" role="alert">
          {formError}
        </p>
      )}
      <div className="flex gap-2">
        <button type="submit" className={buttonClass('primary', 'w-60')} disabled={busy}>
          저장
        </button>
        {initial && (
          <DeleteReviewButton reviewId={initial.id} after={`/mypage/orders/${orderId}`}
                              className={buttonClass('outline', 'w-60')} />
        )}
      </div>
    </form>
  );
}
