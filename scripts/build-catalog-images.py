#!/usr/bin/env python3
"""AI로 만든 상품 사진(data/images/catalog/src/*.jpg)을 카드 비율(5:6) WebP로 바꾼다.

사진 목록과 만든 프롬프트는 data/images/catalog/manifest.json에 있다.
상품마다 세부 유형과 (상품 id % 4 + 1)번 색의 사진을 쓴다(product V11, order V4 마이그레이션).

    python3 -I scripts/build-catalog-images.py
"""
import json
import pathlib
import sys

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent / 'data' / 'images' / 'catalog'
WIDTH, HEIGHT = 750, 900


def convert(src: pathlib.Path, dst: pathlib.Path) -> None:
    with Image.open(src) as im:
        im = im.convert('RGB')
        w, h = im.size
        # 5:6으로 가운데를 잘라 낸다
        target = WIDTH / HEIGHT
        if w / h > target:
            nw = round(h * target)
            im = im.crop(((w - nw) // 2, 0, (w - nw) // 2 + nw, h))
        else:
            nh = round(w / target)
            im = im.crop((0, (h - nh) // 2, w, (h - nh) // 2 + nh))
        im.resize((WIDTH, HEIGHT), Image.LANCZOS).save(dst, 'WEBP', quality=80, method=6)


def main() -> int:
    items = json.loads((ROOT / 'manifest.json').read_text())['items']
    missing = [i['file'] for i in items if not (ROOT / 'src' / f"{i['file']}.jpg").is_file()]
    if missing:
        print('사진이 없습니다:', ', '.join(missing), file=sys.stderr)
        return 1
    for i in items:
        convert(ROOT / 'src' / f"{i['file']}.jpg", ROOT / f"{i['file']}.webp")
    print(f'{len(items)}장을 바꿨습니다')
    return 0


if __name__ == '__main__':
    sys.exit(main())
