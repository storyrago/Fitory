import type { ApiResult } from './client-api';
import type { PhotoUploadStart } from './review';
import type { ErrorBody } from './types';

/** 화면의 사진 한 장. 저장된 사진은 objectKey가 있고 file이 null, 새로 고른 사진은 그 반대다. */
export type PhotoItem = { id: string; url: string; objectKey: string | null; file: Blob | null };

export type UploadDeps = {
  /** POST /api/reviews/photo-uploads */
  start(contentType: string, size: number): Promise<ApiResult<PhotoUploadStart>>;
  /** 받은 주소로 PUT. 성공하면 true. */
  put(url: string, file: Blob): Promise<boolean>;
};

export type UploadOutcome =
  | { ok: true; items: PhotoItem[]; keys: string[] }
  | { ok: false; items: PhotoItem[]; failure: { status: number; error: ErrorBody } | null };

type One = { item: PhotoItem; failure?: { status: number; error: ErrorBody } | null };

async function uploadOne(item: PhotoItem, deps: UploadDeps): Promise<One> {
  if (item.objectKey !== null || item.file === null) {
    return { item };
  }
  const start = await deps.start(item.file.type, item.file.size);
  if (!start.ok) {
    return { item, failure: { status: start.status, error: start.error } };
  }
  if (!(await deps.put(start.data.uploadUrl, item.file))) {
    return { item, failure: null };
  }
  return { item: { ...item, objectKey: start.data.objectKey, file: null } };
}

/** 새 사진을 한꺼번에 올린다. 결과의 items는 화면 상태를 바꿀 때 그대로 쓴다. */
export async function uploadPhotos(items: PhotoItem[], deps: UploadDeps): Promise<UploadOutcome> {
  const results = await Promise.all(items.map((item) => uploadOne(item, deps)));
  const next = results.map((r) => r.item);
  const failed = results.find((r) => r.failure !== undefined);
  if (failed) {
    return { ok: false, items: next, failure: failed.failure ?? null };
  }
  return { ok: true, items: next, keys: next.map((i) => i.objectKey as string) };
}
