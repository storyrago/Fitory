import assert from 'node:assert/strict';
import { test } from 'node:test';
import { materialRows, materialText, seasonText, type MaterialFields } from './material.ts';

const coat: MaterialFields = {
  category: 'OUTER', thickness: 'THICK', sheerness: 'NONE', stretch: 'SLIGHT', hasLining: true,
  materials: [{ fiber: 'WOOL', percent: 70 }, { fiber: 'POLYESTER', percent: 30 }], seasons: ['FALL', 'WINTER'],
};

test('혼용률을 비율 순서대로 한 줄로 쓴다', () => {
  assert.equal(materialText(coat.materials), '울 70%, 폴리에스터 30%');
  assert.equal(materialText([]), '');
});

test('계절은 봄·여름·가을·겨울 순서이고 넷이면 사계절이다', () => {
  assert.equal(seasonText(['WINTER', 'FALL']), '가을·겨울');
  assert.equal(seasonText(['SUMMER']), '여름');
  assert.equal(seasonText(['WINTER', 'SPRING', 'FALL', 'SUMMER']), '사계절');
});

test('값이 있는 항목만 표의 줄로 만든다', () => {
  assert.deepEqual(materialRows(coat), [
    { label: '소재', value: '울 70%, 폴리에스터 30%' },
    { label: '두께감', value: '두꺼움' },
    { label: '비침', value: '없음' },
    { label: '신축성', value: '약간 있음' },
    { label: '안감', value: '있음' },
    { label: '계절', value: '가을·겨울' },
  ]);
  const empty: MaterialFields = {
    category: 'TOP', thickness: null, sheerness: null, stretch: null, hasLining: null, materials: [], seasons: [],
  };
  assert.deepEqual(materialRows(empty), []);
});
