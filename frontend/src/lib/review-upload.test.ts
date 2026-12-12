import assert from 'node:assert/strict';
import { test } from 'node:test';
import { uploadPhotos, type PhotoItem, type UploadDeps } from './review-upload.ts';

function saved(id: string, key: string): PhotoItem {
  return { id, url: `https://photos.test/${key}`, objectKey: key, file: null };
}

function picked(id: string, type = 'image/png'): PhotoItem {
  return { id, url: `blob:${id}`, objectKey: null, file: new Blob([new Uint8Array(10)], { type }) };
}

function deps(failPutFor: string[] = [], startStatus = 201): UploadDeps & { puts: string[] } {
  let n = 0;
  const puts: string[] = [];
  return {
    puts,
    async start(contentType, size) {
      if (startStatus !== 201) {
        return { ok: false, status: startStatus, error: { code: 'PHOTO_STORAGE_UNAVAILABLE', message: 'x', fieldErrors: [] } };
      }
      n += 1;
      assert.equal(size, 10);
      return { ok: true, data: { objectKey: `k${n}`, uploadUrl: `https://r2.test/k${n}`, expiresAt: '' } };
    },
    async put(url) {
      puts.push(url);
      return !failPutFor.some((key) => url.endsWith(key));
    },
  };
}

test('새 사진만 올리고 순서대로 키를 준다', async () => {
  const d = deps();
  const out = await uploadPhotos([saved('a', 'old'), picked('b'), picked('c')], d);

  assert.equal(out.ok, true);
  assert.ok(out.ok);
  assert.deepEqual(out.keys, ['old', 'k1', 'k2']);
  assert.equal(d.puts.length, 2);
  assert.deepEqual(out.items.map((i) => i.objectKey), ['old', 'k1', 'k2']);
  assert.equal(out.items[1].file, null);
  // 미리보기 주소는 그대로 쓴다
  assert.equal(out.items[1].url, 'blob:b');
});

test('하나라도 못 올리면 실패지만 올라간 사진은 키를 가진다', async () => {
  const out = await uploadPhotos([picked('b'), picked('c')], deps(['k2']));

  assert.equal(out.ok, false);
  assert.ok(!out.ok);
  assert.equal(out.failure, null);
  assert.equal(out.items[0].objectKey, 'k1');
  assert.equal(out.items[1].objectKey, null);
  assert.ok(out.items[1].file);
});

test('업로드 주소를 받지 못하면 그 응답을 돌려준다', async () => {
  const out = await uploadPhotos([picked('b')], deps([], 503));

  assert.ok(!out.ok);
  assert.equal(out.failure?.status, 503);
});

test('새 사진이 없으면 아무것도 부르지 않는다', async () => {
  const d = deps();
  const out = await uploadPhotos([saved('a', 'old')], d);

  assert.ok(out.ok);
  assert.deepEqual(out.keys, ['old']);
  assert.equal(d.puts.length, 0);
});
