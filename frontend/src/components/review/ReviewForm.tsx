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
    <form className="form review-form" onSubmit={(e) => { e.preventDefault(); save(); }}>
      <p>{label}</p>

      <div className="field">
        <span id="rating-label">별점</span>
        <span className="stars" role="group" aria-labelledby="rating-label">
          {[1, 2, 3, 4, 5].map((n) => (
            <button key={n} type="button" aria-label={`별점 ${n}점`} aria-pressed={rating === n}
                    className={n <= rating ? 'on' : undefined} onClick={() => setRating(n)}>
              ★
            </button>
          ))}
        </span>
        {errors.rating && <p className="field-error">{errors.rating}</p>}
      </div>

      <div className="field">
        <label htmlFor="review-content">후기</label>
        <textarea id="review-content" rows={6} value={content} maxLength={CONTENT_MAX + 200}
                  onChange={(e) => setContent(e.target.value)} />
        <p className="muted">{contentCount(content)} / {CONTENT_MAX}</p>
        {errors.content && <p className="field-error">{errors.content}</p>}
      </div>

      <div className="field">
        <span id="fit-label">핏 (고르지 않아도 돼요)</span>
        <span className="choices" role="group" aria-labelledby="fit-label">
          {FIT_FEEDBACK_CHOICES.map((c) => (
            <button key={c.value} type="button" aria-pressed={fit === c.value}
                    onClick={() => setFit(nextFitFeedback(fit, c.value))}>
              {c.label}
            </button>
          ))}
        </span>
      </div>

      <div className="field">
        <label htmlFor="review-photos">사진 (최대 {MAX_PHOTOS}장, 한 장에 5MB까지)</label>
        <input id="review-photos" ref={fileInput} type="file" accept="image/jpeg,image/png,image/webp" multiple
               disabled={busy || photos.length >= MAX_PHOTOS} onChange={(e) => addFiles(e.target.files)} />
        <ul className="photo-previews" aria-label="고른 사진">
          {photos.map((p, i) => (
            <li key={p.id}>
              <img src={p.url} alt={`사진 ${i + 1}`} />
              <button type="button" className="link-button" disabled={busy}
                      onClick={() => setPhotos(photos.filter((x) => x.id !== p.id))}>
                빼기
              </button>
            </li>
          ))}
        </ul>
        {errors.photoKeys && <p className="field-error">{errors.photoKeys}</p>}
      </div>

      {phase === 'uploading' && <p role="status">사진 올리는 중</p>}
      {formError && (
        <p className="form-error" role="alert">
          {formError}
        </p>
      )}
      <div className="form-actions">
        <button type="submit" className={buttonClass('primary')} disabled={busy}>
          저장
        </button>
        {initial && <DeleteReviewButton reviewId={initial.id} after={`/mypage/orders/${orderId}`} />}
      </div>
    </form>
  );
}
