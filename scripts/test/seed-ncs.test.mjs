// 시드 NCS 능력단위·카드 연결 생성기 (K-2a AC1·AC2). 스냅샷 + 카드 frontmatter `ncs:` → R__seed_ncs_units.sql
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { test } from 'node:test';
import { ROOT } from '../lib/common.mjs';
import { CATEGORY_ORDER, parseCard, renderCard } from '../lib/seed/card.mjs';
import { checkFormat } from '../lib/seed/format.mjs';
import { buildNcsSql, cardNcsCodes, ncsProblems, parseNcsCodes, toKstDatetime } from '../lib/seed/ncs.mjs';

const unit = (code, over = {}) => ({
  code,
  name: `단위 ${code}`,
  level: 5,
  definition: `${code}이란 '따옴표'와 \\역슬래시가 든 정의다.`,
  largeClass: '정보통신',
  middleClass: '정보기술',
  smallClass: '정보기술개발',
  subClass: '응용SW엔지니어링',
  sourceLinkedOn: '2023-12-29',
  ...over,
});
const SNAP = {
  source: { provider: '한국산업인력공단', fetchedAt: '2026-12-02T07:30:00.000Z' },
  units: [unit('A_1'), unit('B_1', { sourceLinkedOn: null }), unit('C_1')],
};
const DEFAULTS = { java: ['A_1'], spring: ['A_1', 'B_1'] };

const card = (file, front = {}) => {
  const c = parseCard(
    renderCard(
      { name: front.name ?? '카드', category: front.category ?? 'java', difficulty: 'BEGINNER', summary: '요약', body: '본문', example_code: '', reference_url: 'https://docs.oracle.com/javase/' },
      [{ lang: 'java', code: 'int a = 1;' }],
    ),
    file,
  );
  if (front.ncs !== undefined) c.front.ncs = front.ncs;
  return c;
};

test('AC2_ncs 값은 쉼표로 나눈 코드 목록이고 중복·빈칸은 버린다', () => {
  assert.deepEqual(parseNcsCodes('A_1, B_1 ,A_1,,'), ['A_1', 'B_1']);
  assert.deepEqual(parseNcsCodes(''), []);
  assert.deepEqual(parseNcsCodes(undefined), []);
});

test('AC2_frontmatter ncs가 있으면 그것을, 없으면 카테고리 기본 연결을 쓴다', () => {
  assert.deepEqual(cardNcsCodes(card('data/seed/concepts/java/a.md'), DEFAULTS), ['A_1']);
  assert.deepEqual(cardNcsCodes(card('data/seed/concepts/java/a.md', { ncs: 'C_1' }), DEFAULTS), ['C_1']);
  assert.deepEqual(cardNcsCodes(card('data/seed/concepts/vue/a.md', { category: 'vue' }), DEFAULTS), []);
});

test('AC2_스냅샷에 없는 코드·연결 없는 카드·기본 연결의 없는 코드를 알린다', () => {
  const cards = [card('data/seed/concepts/java/a.md', { name: 'A', ncs: 'A_1, Z_9' }), card('data/seed/concepts/vue/v.md', { name: 'V', category: 'vue' }), card('data/seed/concepts/java/ok.md', { name: 'OK' })];
  const problems = ncsProblems(cards, SNAP, { ...DEFAULTS, cs: ['Y_8'] });
  assert.deepEqual(
    problems.map((p) => [p.file, p.message.split(':')[0]]),
    [
      ['data/seed/concepts/java/a.md', '스냅샷에 없는 NCS 코드 Z_9'],
      ['data/seed/concepts/vue/v.md', '연결할 NCS 능력단위가 없음 (frontmatter의 ncs 값도, 카테고리 vue의 기본 연결도 없음)'],
      ['backend/src/main/resources/ncs/category-defaults.json', '스냅샷에 없는 NCS 코드 Y_8 (카테고리 cs)'],
    ],
  );
  assert.deepEqual(ncsProblems([card('data/seed/concepts/java/ok.md')], SNAP, DEFAULTS), []);
});

test('AC1_능력단위 upsert는 코드 순이고 관리자 동기화가 더 최근이면 덮어쓰지 않는다', () => {
  const sql = buildNcsSql({ ...SNAP, units: [...SNAP.units].reverse() }, [], DEFAULTS);
  assert.equal(buildNcsSql(SNAP, [], DEFAULTS), sql);
  assert.match(sql, /^-- 생성 파일, 직접 고치지 말 것/);
  const codes = [...sql.matchAll(/^\('([A-Z]_1)'/gm)].map((m) => m[1]);
  assert.deepEqual(codes, ['A_1', 'B_1', 'C_1']);
  assert.match(sql, /'A_1이란 ''따옴표''와 \\\\역슬래시가 든 정의다\.'/);
  assert.match(sql, /'2023-12-29', '2026-12-02 16:30:00'\)/);
  assert.match(sql, /'B_1'.*\n.*NULL, '2026-12-02 16:30:00'\)/);
  assert.match(sql, /name {13}= IF\(seed\.synced_at >= ncs_units\.synced_at, seed\.name, ncs_units\.name\)/);
  // synced_at은 맨 마지막에 바꾼다 (앞 줄들이 바뀌기 전 값을 비교하도록)
  assert.match(sql, /synced_at {8}= GREATEST\(seed\.synced_at, ncs_units\.synced_at\);\n/);
});

test('AC2_시드 카드 연결은 지운 뒤 카드 이름으로 다시 넣는다 (카드 생성 순)', () => {
  const cards = [card('data/seed/concepts/spring/b.md', { name: "빈'스코프", category: 'spring' }), card('data/seed/concepts/java/a.md', { name: '예외', ncs: 'C_1' })];
  const sql = buildNcsSql(SNAP, cards, DEFAULTS);
  assert.equal(buildNcsSql(SNAP, [...cards].reverse(), DEFAULTS), sql);
  assert.match(sql, /DELETE cnu FROM concept_ncs_units cnu JOIN concepts c ON c\.id = cnu\.concept_id WHERE c\.source = 'SEED';/);
  const links = [...sql.matchAll(/SELECT '([^']*(?:''[^']*)*)' AS name, '(\w+)' AS ncs_code|UNION ALL SELECT '([^']*(?:''[^']*)*)', '(\w+)'/g)].map((m) => [m[1] ?? m[3], m[2] ?? m[4]]);
  assert.deepEqual(links, [
    ['예외', 'C_1'],
    ["빈''스코프", 'A_1'],
    ["빈''스코프", 'B_1'],
  ]);
  assert.match(sql, /\) l ON l\.name = c\.name\nWHERE c\.source = 'SEED';/);
});

test('AC1_시각은 KST DATETIME으로 쓴다', () => {
  assert.equal(toKstDatetime('2026-12-02T15:30:00.000Z'), '2026-12-03 00:30:00');
  assert.equal(toKstDatetime('2026-12-02T16:30:00+09:00'), '2026-12-02 16:30:00');
});

test('AC2_형식 검사는 ncs 키를 허용한다', () => {
  const c = card('data/seed/concepts/java/a.md', { ncs: 'A_1' });
  const results = checkFormat([c], { src: 'data/seed/concepts', categories: new Set(CATEGORY_ORDER), hosts: new Set(['docs.oracle.com']) });
  assert.ok(!results.some((r) => r.item === 'ncs'), JSON.stringify(results.filter((r) => r.item === 'ncs')));
});

test('AC2_카테고리 기본 연결은 12종 카테고리를 모두 덮는다', () => {
  const defaults = JSON.parse(readFileSync(join(ROOT, 'backend/src/main/resources/ncs/category-defaults.json'), 'utf8'));
  assert.deepEqual(Object.keys(defaults).sort(), [...CATEGORY_ORDER].sort());
  for (const codes of Object.values(defaults)) assert.ok(codes.length >= 1);
});
