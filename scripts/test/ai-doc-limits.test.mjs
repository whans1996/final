// 산출물 08(AI 활용)의 개념 추출 상한·스키마 수가 코드와 같은지 본다 (강사 리뷰 26: 상한을 두 번 올리며 문서를 놓쳤다).
import assert from 'node:assert/strict';
import { readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import { test } from 'node:test';
import { ROOT } from '../lib/common.mjs';

const read = (path) => readFileSync(join(ROOT, path), 'utf8');
const DOC = 'docs/산출물/08-외부API-생성형AI-활용.md';

test('산출물 08의 F-08 입력 상한·다시 뽑기 횟수가 application.yml과 같다', () => {
  const row = read(DOC).split(/\r?\n/).find((line) => line.startsWith('| F-08 개념 추출 |'));
  assert.ok(row, 'F-08 행이 없다');
  const concept = read('backend/src/main/resources/application.yml').match(/^ {2}concept:\r?\n([\s\S]*?)^ {0,2}\S/m)?.[1];
  assert.ok(concept, 'application.yml에 analysis.concept이 없다');
  const value = (key) => {
    const m = concept.match(new RegExp(`^ {4}${key}: (\\d+)`, 'm'));
    assert.ok(m, `application.yml concept에 ${key}가 없다`);
    return Number(m[1]);
  };
  const catalog = value('catalog-max-chars');
  const fileList = value('file-list-max-chars');
  const total = value('max-chars');
  for (const [label, chars] of [
    ['카드 목록', catalog],
    ['파일 목록', fileList],
    ['파일당', value('max-file-chars')],
    ['합계', total],
    ['코드에 남는 최소 몫', total - catalog - fileList],
  ]) {
    const text = `${chars.toLocaleString('en-US')}자`;
    // 앞에 숫자가 붙은 값은 세지 않는다 (33,000자 안의 3,000자)
    assert.match(row, new RegExp(`(?<![\\d,])${text}`), `F-08 행에 ${label} ${text}가 없다`);
  }
  assert.ok(row.includes(`최대 ${value('max-reruns')}회 다시 뽑`), 'F-08 행의 다시 뽑기 횟수가 max-reruns와 다르다');
});

test('산출물 08의 스키마 개수가 llm-schemas 파일 수와 같다', () => {
  const count = readdirSync(join(ROOT, 'backend/src/main/resources/llm-schemas')).filter((name) => name.endsWith('.json')).length;
  assert.ok(read(DOC).includes(`\`llm-schemas/<stage>.json\` ${count}개`), `산출물 08 1.1절의 스키마 수를 ${count}개로 고친다`);
});
