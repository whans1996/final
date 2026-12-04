// 로드맵 R-1: docs/로드맵.md 파싱, PR·브랜치로 상태 계산, 배너·블록·다음 항목·지난 넘겨주는 시점 (gh 호출 없는 부분)
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { commitVerdict } from '../lib/commit-msg.mjs';
import { sessionBanner } from '../lib/common.mjs';
import {
  ROADMAP_FILE,
  bannerLines,
  branchMatches,
  daysBetween,
  fetchRoadmapPrs,
  loadView,
  mentionedMergedPrs,
  mentionsSinceAt,
  nextMentionsSeenAt,
  newlyOverdue,
  overduePayload,
  overdueOutcome,
  roadmapRefIssues,
  nextItem,
  nextItemLine,
  overdueMessage,
  normalizeItemId,
  parseRoadmap,
  receivedHandoffs,
  receivedLines,
  roadmapBlock,
  roadmapRefs,
  roadmapStatus,
  roadmapView,
  seoulToday,
} from '../lib/roadmap.mjs';

const MD = `# 로드맵
- 연도: 2026

## 항목

| ID | 담당 | 트랙 | 시작 | 끝 | 의존 | 할 일 | 모델 |
|---|---|---|---|---|---|---|---|
| HP-1 | A | 4 하네스 | 11/26 | 11/26 | - | 가드 | Opus/high |
| HP-2 | A | 4 하네스 | 11/26 | 11/27 | HP-1 | 로드맵 | Opus/high |
| HP-3 | A | 4 하네스 | 11/27 | 11/28 | HP-2 | 표시 | Opus/high |
| E-1 | A | 1 분석 | 11/26 | 11/29 | - | 러너 | Opus/high |
| P-1a | A | 1 분석 | 11/29 | 12/02 | - | 프로젝트 | Opus/high |
| V-2 | B | B | 11/26 | 11/28 | - | 평가 세트 | Opus/medium |
| ST-1 | A·B | 공통 | 12/15 | 12/20 | - | 안정화 | Opus/medium |

## 넘겨주는 시점

| 날짜 | 주는 쪽 | 받는 쪽 | 항목 | 넘기는 것 | 풀리는 작업 |
|---|---|---|---|---|---|
| 11/28 | B | A | V-2 | 평가 세트 고정 | 기준선 |
| 11/29 | A | B | E-1 | 러너 머지 | 기준선 |
| 12/02 | A | A·B | P-1a | API | T-1 |

## 공통 일정

| 날짜 | 일정 |
|---|---|
| 12/14 | 기능 동결 |
`;

const view = (prs = [], branches = [], today = '2026-11-26', opts) => {
  const r = parseRoadmap(MD);
  // 조회 실패(statusOk: false)는 loadView처럼 prs를 null로 넘긴다
  return roadmapView(r, roadmapStatus(r.items, { prs: opts?.statusOk === false ? null : prs, branches }), today, opts);
};
const merged = (number, body, headRefName = 'feature/x') => ({ number, state: 'MERGED', body, headRefName });

test('실제 docs/로드맵.md는 형식 오류 없이 읽힌다 (표 머리·열 순서·날짜·의존·넘겨주는 항목)', () => {
  const r = parseRoadmap(readFileSync(ROADMAP_FILE, 'utf8'));
  assert.deepEqual(r.errors, []);
  assert.ok(r.items.length >= 10);
  assert.ok(r.handoffs.length >= 1 && r.events.length >= 1);
  for (const i of r.items) assert.ok(i.owners.length && i.start && i.end && i.model, i.id);
});

test('parseRoadmap은 표를 항목·넘겨주는 시점·공통 일정으로 읽는다', () => {
  const r = parseRoadmap(MD);
  assert.deepEqual(r.errors, []);
  assert.equal(r.year, 2026);
  assert.deepEqual(r.items[1], {
    id: 'HP-2',
    owners: ['dh'],
    owner: 'A',
    track: '4 하네스',
    start: '2026-11-26',
    end: '2026-11-27',
    deps: ['HP-1'],
    task: '로드맵',
    model: 'Opus/high',
  });
  assert.deepEqual(r.items.at(-1).owners, ['dh', 'js']);
  assert.deepEqual(r.handoffs[2].toKeys, ['dh', 'js']);
  assert.deepEqual(r.events, [{ date: '2026-12-14', text: '기능 동결' }]);
});

test('parseRoadmap은 형식 오류를 모아 알린다', () => {
  const bad = MD.replace('| HP-3 | A | 4 하네스 | 11/27 | 11/28 | HP-2 |', '| HP-3 | C | 4 하네스 | 11/31 | 11/28 | HP-9 |')
    .replace('| E-1 | A | 1 분석 | 11/26 | 11/29 |', '| HP-1 | A | 1 분석 | 11/26 | 11/29 |')
    .replace('| 11/29 | A | B | E-1 |', '| 11/29 | A | B | E-9 |')
    .replace('| 12/14 | 기능 동결 |', '| 12-14 | 기능 동결 |');
  const { errors } = parseRoadmap(bad);
  const has = (s) => assert.ok(errors.some((e) => e.includes(s)), `${s} 없음: ${errors.join(' / ')}`);
  has('HP-3: 담당은');
  has('HP-3: 없는 날짜');
  has('의존 HP-9');
  has('HP-1: ID 중복');
  has('항목 E-9이 항목 표에 없음');
  has('날짜 형식 오류 "12-14"');
  assert.ok(parseRoadmap('# 빈 파일').errors.some((e) => e.includes('연도')));
  assert.ok(parseRoadmap(MD.replace('| 4 하네스 | 11/26 | 11/26 | - | 가드 | Opus/high |', '| 4 하네스 | 11/26 | 11/26 | - | 가드 |')).errors.some((e) => e.includes('열 8개')));
});

test('roadmapRefs는 PR 본문의 Roadmap: 줄을 읽고 템플릿 주석은 무시한다', () => {
  assert.deepEqual(roadmapRefs('## 기능\n- Roadmap: HP-2\n'), [{ id: 'HP-2', partial: false }]);
  assert.deepEqual(roadmapRefs('Roadmap: `K-3a`, K-1 (일부)'), [
    { id: 'K-3a', partial: false },
    { id: 'K-1', partial: true },
  ]);
  assert.deepEqual(roadmapRefs('roadmap: T-1 (partial) · I-2'), [
    { id: 'T-1', partial: true },
    { id: 'I-2', partial: false },
  ]);
  // 템플릿 안내 주석, 문장 속 언급, 값 없는 줄은 상태로 치지 않는다
  assert.deepEqual(roadmapRefs('- Roadmap: <!-- 예) Roadmap: HP-2 -->\n본문에서 Roadmap: 줄을 쓴다'), []);
  // 같은 ID가 일부·완료로 둘 다 있으면 완료
  assert.deepEqual(roadmapRefs('Roadmap: P-1a (일부)\nRoadmap: P-1a'), [{ id: 'P-1a', partial: false }]);
  assert.deepEqual(roadmapRefs('Roadmap: HP-2\r\n'), [{ id: 'HP-2', partial: false }]);
  // 펜스 코드 블록 속 사용 예시는 상태로 치지 않는다 (하네스 PR이 쓰기 쉬움, reviewer)
  assert.deepEqual(roadmapRefs('예시:\n```\nRoadmap: K-3a\n```\nRoadmap: HP-2'), [{ id: 'HP-2', partial: false }]);
  assert.deepEqual(roadmapRefs('예시:\n~~~md\nRoadmap: V-2\n~~~\nRoadmap: HP-2'), [{ id: 'HP-2', partial: false }]);
  // 대소문자가 달라도 같은 ID로 합쳐 완료가 이긴다 (Codex 리뷰)
  assert.deepEqual(roadmapRefs('Roadmap: HP-2 (일부)\nRoadmap: hp-2'), [{ id: 'HP-2', partial: false }]);
});

test('roadmapRefIssues는 형식 오류·없는 ID·대소문자 차이를 알린다 (--check-body)', () => {
  const ids = ['HP-2', 'K-3a', 'T-1'];
  assert.deepEqual(roadmapRefIssues('Roadmap: HP-2, T-1 (일부)', ids), []);
  assert.deepEqual(roadmapRefIssues('- Roadmap: <!-- 안내 -->\n본문', ids), []);
  assert.deepEqual(roadmapRefIssues('Roadmap: HP-2.', ids), ['형식 오류 "HP-2." (예: Roadmap: HP-2, T-1 (일부))']);
  assert.deepEqual(roadmapRefIssues('Roadmap: **HP-2**', ids), ['형식 오류 "**HP-2**" (예: Roadmap: HP-2, T-1 (일부))']);
  assert.deepEqual(roadmapRefIssues('Roadmap: k-3a', ids), ['대소문자가 다름 "k-3a" → K-3a']);
  assert.deepEqual(roadmapRefIssues('Roadmap: HP-9', ids), ['로드맵에 없는 ID "HP-9" (docs/로드맵.md 항목 표)']);
});

test('normalizeItemId는 기능·로드맵 ID를 표준 표기로 바꾸고 형식이 아니면 null (#213 branches.mjs 가드)', () => {
  // 실제 로드맵의 모든 ID는 그대로 돌아온다 (E-1·L-1a·K-3a·HP-3 등을 거부하던 #213)
  const { items } = parseRoadmap(readFileSync(ROADMAP_FILE, 'utf8'));
  for (const { id } of items) assert.equal(normalizeItemId(id), id, id);
  assert.equal(normalizeItemId('e-1'), 'E-1');
  assert.equal(normalizeItemId('l-1A'), 'L-1a');
  assert.equal(normalizeItemId('f-05a'), 'F-05a');
  assert.equal(normalizeItemId('hp-3'), 'HP-3');
  assert.equal(normalizeItemId(' F-26b2 '), 'F-26b2');
  for (const bad of ['', null, 'F14', 'F-', '-1', 'ABCDE-1', 'F-12345', 'F-1abc', 'F-1/x', 'feature/F-14']) assert.equal(normalizeItemId(bad), null, String(bad));
});

test('모든 로드맵 ID는 커밋·PR 제목 범위로 쓸 수 있다 (commit-msg SCOPE·ci.yml pr-title)', () => {
  const { items } = parseRoadmap(readFileSync(ROADMAP_FILE, 'utf8'));
  for (const { id } of items) assert.equal(commitVerdict({ subject: `feat(${id}): 요약`, branch: `feature/${id}-x`, hasCommits: true, merging: false }).fail, null, id);
  // ci.yml의 grep -E 정규식도 같은 형식을 받는다
  const ci = readFileSync(new URL('../../.github/workflows/ci.yml', import.meta.url), 'utf8');
  const pattern = /grep -Eq '([^']+)'/.exec(ci)[1];
  const re = new RegExp(pattern);
  for (const { id } of items) assert.ok(re.test(`feat(${id}): 요약`), `ci.yml pr-title ${id}`);
  assert.ok(!re.test('feat(k-3a): 소문자'));
});

test('branchMatches는 브랜치 이름의 한 부분이 ID로 시작할 때만 맞는다 (F-26b와 F-26b2 구별)', () => {
  assert.ok(branchMatches('feature/K-3a-seed-check', 'K-3a'));
  assert.ok(branchMatches('origin/feature/hp-2-roadmap', 'HP-2'));
  assert.ok(branchMatches('feature/F-26b', 'F-26b'));
  assert.ok(!branchMatches('feature/F-26b2-edges', 'F-26b'));
  assert.ok(!branchMatches('feature/F-26b-ts', 'F-26b2'));
  assert.ok(!branchMatches('feature/common-hp-2', 'HP-2'));
  assert.ok(!branchMatches(null, 'HP-2'));
});

test('roadmapStatus: 머지된 Roadmap 줄 = ✅, 일부·열린 PR·브랜치 = 🔨, 닫힌 PR은 무시, 조회 실패면 unknown', () => {
  const r = parseRoadmap(MD);
  const s = roadmapStatus(r.items, {
    prs: [
      merged(192, 'Roadmap: HP-1'),
      merged(200, 'Roadmap: E-1 (일부)'),
      { number: 201, state: 'OPEN', body: '', headRefName: 'feature/HP-2-roadmap' },
      { number: 202, state: 'CLOSED', body: 'Roadmap: P-1a', headRefName: 'feature/x' },
    ],
    branches: ['feature/V-2-freeze'],
  });
  assert.deepEqual(s.get('HP-1'), { state: 'done', prs: [192], branches: [], doneAt: null });
  // 끝낸 PR의 가장 늦은 머지 시각 (#314 나에게 넘어온 것). 일부 머지는 세지 않는다
  const t = roadmapStatus(r.items, {
    prs: [
      { ...merged(1, 'Roadmap: HP-1'), mergedAt: '2026-11-26T01:00:00Z' },
      { ...merged(2, 'Roadmap: HP-1'), mergedAt: '2026-11-27T01:00:00Z' },
      { ...merged(3, 'Roadmap: E-1 (일부)'), mergedAt: '2026-11-27T01:00:00Z' },
    ],
  });
  assert.equal(t.get('HP-1').doneAt, Date.parse('2026-11-27T01:00:00Z'));
  assert.equal(t.get('E-1').doneAt, null);
  assert.equal(s.get('E-1').state, 'doing');
  assert.deepEqual(s.get('HP-2').prs, [201]);
  assert.equal(s.get('HP-2').state, 'doing');
  assert.equal(s.get('P-1a').state, 'todo');
  assert.equal(s.get('V-2').state, 'doing');
  // PR 본문 ID의 대소문자는 가리지 않는다 (reviewer: k-3a로 적으면 영영 ⬜)
  assert.equal(roadmapStatus(r.items, { prs: [merged(3, 'Roadmap: hp-3')] }).get('HP-3').state, 'done');
  // 머지(완료)가 남은 브랜치보다 이긴다
  assert.equal(roadmapStatus(r.items, { prs: [merged(1, 'Roadmap: V-2')], branches: ['feature/V-2-x'] }).get('V-2').state, 'done');
  const unknown = roadmapStatus(r.items, { prs: null, branches: ['feature/V-2-x'] });
  assert.equal(unknown.get('HP-1').state, 'unknown');
  assert.equal(unknown.get('V-2').state, 'doing');
});

test('roadmapView: 끝 날짜가 지났는데 ✅가 아니면 late, 상태 조회 실패면 지연 판정을 하지 않는다', () => {
  const v = view([merged(1, 'Roadmap: HP-1')], [], '2026-11-28');
  assert.equal(v.byId.get('HP-1').late, false);
  assert.equal(v.byId.get('HP-2').late, true);
  assert.equal(v.byId.get('HP-3').late, false);
  assert.equal(v.handoffs[0].days, 0);
  const off = view([], [], '2026-11-28', { statusOk: false, reason: 'gh 없음' });
  assert.ok(off.items.every((i) => !i.late));
});

test('nextItem: 지금 브랜치 → 같은 트랙 다음 → 의존이 끝난 가장 이른 항목 → 가장 이른 항목', () => {
  const v = view([merged(1, 'Roadmap: HP-1')]);
  assert.equal(nextItem(v, 'dh', { branch: 'feature/E-1-runner' }).item.id, 'E-1');
  assert.equal(nextItem(v, 'dh', { branch: 'feature/E-1-runner' }).why, 'branch');
  // 방금 HP-1을 끝냈으면 같은 트랙의 HP-2
  assert.deepEqual(
    (({ item, why }) => [item.id, why])(nextItem(v, 'dh', { after: 'HP-1' })),
    ['HP-2', 'track'],
  );
  // 기본은 시작 순: HP-2(11/26~27)가 E-1(11/26~29)보다 앞
  assert.equal(nextItem(v, 'dh').item.id, 'HP-2');
  // HP-1이 안 끝났으면 HP-2는 의존 대기 → 의존 없는 E-1
  const v2 = view([]);
  assert.equal(nextItem(v2, 'dh').item.id, 'HP-1');
  const v3 = view([merged(1, 'Roadmap: HP-1, HP-2, HP-3, E-1, P-1a')]);
  assert.equal(nextItem(v3, 'dh').item.id, 'ST-1');
  assert.equal(nextItem(view([merged(1, 'Roadmap: HP-1, HP-2, HP-3, E-1, P-1a, ST-1')]), 'dh'), null);
  // 방금 끝낸 항목(after)은 아직 그 브랜치에 있고 ✅가 아니어도(일부 머지·조회 지연) 다시 고르지 않는다
  assert.deepEqual(
    (({ item, why }) => [item.id, why])(nextItem(view([]), 'dh', { branch: 'feature/HP-1-guard', after: 'HP-1' })),
    ['HP-2', 'track'],
  );
  // 다른 사람 항목은 고르지 않는다
  assert.equal(nextItem(v, 'js').item.id, 'V-2');
});

test('nextItemLine은 추천 모델·의존 대기·지연을 함께 보인다', () => {
  const v = view([], [], '2026-11-28');
  const line = nextItemLine(nextItem(v, 'dh', { branch: 'feature/HP-3-banner' }));
  assert.match(line, /^➡️ 다음 항목: HP-3 표시 \(트랙 4 하네스, 11\/27~11\/28\) · 추천 Opus\/high · 지금 브랜치 · ⏳ 의존 대기 HP-2$/);
  assert.match(nextItemLine(nextItem(v, 'dh')), /HP-1 .*⚠️ 끝 날짜 지남/);
  assert.match(nextItemLine(null), /남은 내 항목이 없습니다/);
});

test('bannerLines: 트랙마다 시작한 다음 항목, D-2 안 넘겨주기 🤝, 지난 것 ⚠️, 그 밖에는 가장 가까운 📅', () => {
  const v = view([merged(1, 'Roadmap: HP-1')], ['feature/HP-2-x']);
  assert.deepEqual(bannerLines(v, 'dh'), ['🗺️ 로드맵: 4 하네스 HP-2 🔨 ~11/27 · 1 분석 E-1 ⬜ ~11/29', '🤝 넘겨주기 D-2: 11/28 B→A V-2 평가 세트 고정']);
  // 상대도 같은 넘겨주는 시점을 본다
  assert.ok(bannerLines(v, 'js').includes('🤝 넘겨주기 D-2: 11/28 B→A V-2 평가 세트 고정'));
  const late = view([merged(1, 'Roadmap: HP-1, HP-2, HP-3')], [], '2026-11-29');
  const lines = bannerLines(late, 'dh');
  assert.ok(lines.includes('⚠️ 넘겨주기 1일 지남: 11/28 B→A V-2 평가 세트 고정'), lines.join('\n'));
  assert.ok(lines.includes('🤝 넘겨주기 D-day: 11/29 A→B E-1 러너 머지'));
  // 트랙 4는 다 끝나 빠지고, 트랙 1은 시작 순으로 E-1 (같은 날 시작한 P-1a보다 앞)
  assert.equal(lines[0], '🗺️ 로드맵: 1 분석 E-1 ⬜ ~11/29');
  // D-2 밖이면 가장 가까운 것 하나
  const early = view([], [], '2026-11-20');
  assert.deepEqual(bannerLines(early, 'dh'), ['📅 다음 넘겨주기 D-8: 11/28 B→A V-2 평가 세트 고정']);
  // 상태를 모르면 지남 대신 미확인, 실패 줄
  const off = view([], [], '2026-11-29', { statusOk: false, reason: 'gh 없음' });
  const offLines = bannerLines(off, 'dh');
  // 지난 넘겨주기는 끝났는지 모르므로 줄마다 보이지 않고 실패 줄에 건수만 (조회 실패 때 배너가 넘치지 않게)
  assert.deepEqual(offLines, [
    '🗺️ 로드맵: 4 하네스 HP-1 ❔ ~11/26 · 1 분석 E-1 ❔ ~11/29',
    '🤝 넘겨주기 D-day: 11/29 A→B E-1 러너 머지 (상태 미확인)',
    '❔ 로드맵 상태 조회 실패 (gh 없음, 지난 넘겨주기 1건 확인 못 함) → node scripts/roadmap.mjs',
  ]);
  assert.deepEqual(bannerLines(view([], [], '2026-11-20', { statusOk: false, reason: 'x' }), 'dh'), [
    '📅 다음 넘겨주기 D-8: 11/28 B→A V-2 평가 세트 고정 (상태 미확인)',
    '❔ 로드맵 상태 조회 실패 (x) → node scripts/roadmap.mjs',
  ]);
});

test('roadmapBlock은 지금 할 일·내 남은 항목·상대 이번 기간·넘겨주는 시점·공통 일정을 담는다', () => {
  const v = view([merged(1, 'Roadmap: HP-1')], ['feature/HP-2-x']);
  const block = roadmapBlock(v, 'dh', { branch: 'feature/HP-2-x', peerName: '김준섭' });
  assert.match(block, /^## 로드맵 \(docs\/로드맵\.md · 오늘 11\/26/);
  assert.match(block, /- 지금 세션에서 할 일: HP-2 로드맵 .*지금 브랜치/);
  assert.match(block, /- 내 남은 항목 \(시작 순, 5개\):\n {2}- 🔨 HP-2 11\/26~11\/27 \[4 하네스\] 로드맵 \(feature\/HP-2-x\)/);
  assert.ok(!block.includes('HP-1 11/26'), '끝난 항목은 뺀다');
  assert.match(block, /- 김준섭\(B\) 이번 기간:\n {2}- ⬜ V-2/);
  assert.match(block, /🤝 11\/28 \(D-2\) B→A V-2 평가 세트 고정 → 기준선 \(항목 ⬜\)/);
  assert.match(block, /- 공통 일정: 12\/14 \(D-18\) 기능 동결/);
  assert.match(roadmapBlock(view([], [], '2026-11-26', { statusOk: false, reason: 'x' }), 'dh'), /❔ 상태 조회 실패 \(x\)/);
});

test('receivedHandoffs: 받는 쪽이고 주는 쪽 PR이 3일 안에 머지된 넘겨주기만, 혼자 주고받기·머지 시각 모름·상태 모름은 뺀다 (#314)', () => {
  const at = (number, body, mergedAt) => ({ ...merged(number, body), mergedAt });
  // V-2(B→A) PR이 11/27 01시(UTC) 머지: 3일 뒤까지 보이고 그 뒤 빠진다
  const done = (today) => view([at(5, 'Roadmap: V-2', '2026-11-27T01:00:00Z'), at(6, 'Roadmap: P-1a', '2026-11-27T01:00:00Z')], [], today);
  const day = (iso) => ({ now: Date.parse(iso) });
  assert.deepEqual(receivedHandoffs(done('2026-11-27'), 'dh', day('2026-11-27T02:00:00Z')).map((h) => h.item), ['V-2']);
  assert.deepEqual(receivedHandoffs(done('2026-11-30'), 'dh', day('2026-11-30T00:59:00Z')).map((h) => h.item), ['V-2']);
  assert.deepEqual(receivedHandoffs(done('2026-11-30'), 'dh', day('2026-11-30T01:01:00Z')), []);
  // P-1a는 A→A·B: B에게는 넘어온 것, A에게는 혼자 주고받기라 뺀다
  assert.deepEqual(receivedHandoffs(done('2026-11-27'), 'js', day('2026-11-27T02:00:00Z')).map((h) => h.item), ['P-1a']);
  // 머지 시각을 모르면(옛 PR 목록) 뺀다, 끝나지 않은 것은 뺀다(🤝 줄이 맡는다), 상태를 모르면 뺀다
  assert.deepEqual(receivedHandoffs(view([merged(5, 'Roadmap: V-2')], [], '2026-11-26'), 'dh'), []);
  assert.deepEqual(receivedHandoffs(view([], [], '2026-11-26'), 'dh'), []);
  assert.deepEqual(receivedHandoffs(view([at(5, 'Roadmap: V-2', '2026-11-27T01:00:00Z')], [], '2026-11-27', { statusOk: false, reason: 'x' }), 'dh', day('2026-11-27T02:00:00Z')), []);
  // 일부(Roadmap: V-2 (일부)) 머지는 끝난 것이 아니다
  assert.deepEqual(receivedHandoffs(view([at(5, 'Roadmap: V-2 (일부)', '2026-11-27T01:00:00Z')], [], '2026-11-27'), 'dh', day('2026-11-27T02:00:00Z')), []);
  // 블록에도 넘어온 것 절이 생긴다 (지금 시각 기준이라 방금 머지한 것으로 만든다)
  const fresh = view([at(5, 'Roadmap: V-2', new Date().toISOString())], [], '2026-11-29');
  assert.match(roadmapBlock(fresh, 'dh'), /- 📥 나에게 넘어온 것[^\n]*\n {2}- 📥 11\/28 B→A V-2 평가 세트 고정 → 기준선/);
});

test('mentionedMergedPrs: 나를 @멘션한 상대의 3일 안 머지 PR만 (#314)', () => {
  const now = Date.parse('2026-12-04T03:00:00Z');
  const pr = (number, body, { state = 'MERGED', mergedAt = '2026-12-03T00:00:00Z', login = 'JoonseobKim', title = `PR ${number}` } = {}) => ({ number, state, body, mergedAt, author: { login }, title });
  const prs = [
    pr(1, '공통 파일 변경 @whans1996 확인 부탁'),
    pr(2, '@whans1996x 다른 계정'),
    pr(3, '@whans1996', { state: 'OPEN', mergedAt: null }),
    pr(4, '@whans1996', { mergedAt: '2026-11-30T00:00:00Z' }),
    pr(5, '@WHANS1996 대소문자', { mergedAt: '2026-12-02T00:00:00Z' }),
    pr(6, '@whans1996 내 PR', { login: 'whans1996' }),
    pr(7, '멘션 없음'),
  ];
  assert.deepEqual(mentionedMergedPrs(prs, 'whans1996', { now }).map((p) => p.number), [5, 1]);
  // 세션 시작은 직전 확인 시각을 since로 준다: 그 뒤 머지만
  assert.deepEqual(mentionedMergedPrs(prs, 'whans1996', { now, since: Date.parse('2026-12-02T12:00:00Z') }).map((p) => p.number), [1]);
  assert.deepEqual(mentionedMergedPrs(prs, null, { now }), []);
  assert.deepEqual(mentionedMergedPrs(null, 'whans1996', { now }), []);
  // GitHub가 알리지 않는 곳은 멘션이 아니다: PR 템플릿 HTML 주석, 코드, 이메일·URL
  const quiet = [
    pr(10, '영역 오너(머지): <!-- @whans1996 (A) 또는 @JoonseobKim (B) -->'),
    pr(11, '명령 `gh pr edit --add-reviewer @whans1996`'),
    pr(12, '```\n@whans1996\n```'),
    pr(13, '메일 x@whans1996.dev · https://example.com/@whans1996'),
    pr(14, '공통 파일 변경 (@whans1996)'),
  ];
  assert.deepEqual(mentionedMergedPrs(quiet, 'whans1996', { now }).map((p) => p.number), [14]);
});

test('멘션 PR 기준 시각: 보여 준 때 뒤·최대 3일, PR 조회에 실패한 세션은 기준을 옮기지 않는다 (#314 reviewer)', () => {
  const now = Date.parse('2026-12-04T03:00:00Z');
  const day = 86_400_000;
  assert.equal(mentionsSinceAt(null, now), now - 3 * day);
  assert.equal(mentionsSinceAt(now - day, now), now - day);
  assert.equal(mentionsSinceAt(now - 10 * day, now), now - 3 * day);
  // 조회 실패 → 그대로, 성공 → 지금. 실패한 세션 다음 세션은 그 전에 머지된 멘션 PR을 아직 본다
  const seen = now - 2 * day;
  assert.equal(nextMentionsSeenAt(seen, false, now), seen);
  assert.equal(nextMentionsSeenAt(undefined, false, now), null);
  assert.equal(nextMentionsSeenAt(seen, true, now), now);
  // peer-watch는 이 기준을 그대로 넘긴다 (덮어쓰면 기준이 사라져 3일 창 전체가 다시 뜬다)
  assert.match(readFileSync(new URL('../../.claude/hooks/peer-watch.mjs', import.meta.url), 'utf8'), /mentionsSeenAt: prev\?\.mentionsSeenAt \?\? null/);
});

test('receivedLines와 배너: 나에게 넘어온 것을 환경 줄 바로 다음, 경고보다 먼저 보인다 (#314)', () => {
  const v = view([{ ...merged(5, 'Roadmap: V-2'), mergedAt: new Date().toISOString() }], [], '2026-11-29');
  const lines = receivedLines({
    handoffs: receivedHandoffs(v, 'dh'),
    issues: [{ number: 320, title: 'EV-1r 시작 가능' }, { number: 321, title: 'x' }],
    prs: [{ number: 349, title: '공통 버튼' }],
  });
  assert.deepEqual(lines, ['📥 넘어옴: 11/28 B→A V-2 평가 세트 고정 → 기준선', '📥 넘겨받은 이슈: #320 EV-1r 시작 가능 외 1개', '📥 나를 멘션한 머지 PR: #349 공통 버튼']);
  assert.deepEqual(receivedLines(), []);
  // 모델 컨텍스트(full)는 줄이지 않는다: 멘션 PR은 보여 준 것으로 쳐 다음 세션에 다시 뜨지 않으므로 "외 n개"면 영영 놓친다 (Codex P2)
  const many = Array.from({ length: 5 }, (_, i) => ({ number: 400 + i, title: `PR ${i}` }));
  assert.match(receivedLines({ prs: many })[0], / 외 2개$/);
  const full = receivedLines({ prs: many, issues: [{ number: 320, title: 'a' }, { number: 321, title: 'b' }] }, { full: true });
  assert.equal(full.length, 7);
  assert.deepEqual(full.slice(0, 2), ['📥 넘겨받은 이슈: #320 a', '📥 넘겨받은 이슈: #321 b']);
  assert.equal(full[6], '📥 나를 멘션한 머지 PR: #404 PR 4 (`gh pr view 404`)');
  const src2 = readFileSync(new URL('../../.claude/hooks/session-start.mjs', import.meta.url), 'utf8');
  assert.match(src2, /receivedFull = receivedLines\(what, \{ full: true \}\)/);
  assert.match(src2, /receivedFull\.map\(/);
  const banner = sessionBanner({ pc: { id: 'dh-home', owner: '김동환', label: '김동환 집' }, branch: 'b', receivedLines: lines, warnings: ['경고'] }).split('\n');
  assert.deepEqual(banner.slice(1, 5), ['환경 ✅', ...lines]);
  assert.equal(banner[5], '⚠️ 경고');
  // session-start는 넘어온 것을 배너와 모델 컨텍스트 맨 위에 넘긴다
  const src = readFileSync(new URL('../../.claude/hooks/session-start.mjs', import.meta.url), 'utf8');
  assert.match(src, /receivedLines: received,/);
  assert.match(src, /## 📥 나에게 넘어온 것/);
  // PR 목록에 멘션 판정에 쓰는 필드가 있다
  assert.match(readFileSync(new URL('../lib/roadmap.mjs', import.meta.url), 'utf8'), /'number,state,body,headRefName,title,mergedAt,author'/);
});

test('newlyOverdue: 직전 develop 끝 커밋 날 ≤ D < 오늘인 미완료 넘겨주기만 (push마다 한 번)', () => {
  const v = view([], [], '2026-11-30');
  assert.deepEqual(newlyOverdue(v, '2026-11-28').map((h) => h.item), ['V-2', 'E-1']);
  assert.deepEqual(newlyOverdue(v, '2026-11-29').map((h) => h.item), ['E-1']);
  // 같은 날 두 번째 push: 직전 커밋도 오늘이면 이미 알렸다
  assert.deepEqual(newlyOverdue(v, '2026-11-30'), []);
  assert.deepEqual(newlyOverdue(view([merged(1, 'Roadmap: V-2')], [], '2026-11-30'), '2026-11-28').map((h) => h.item), ['E-1']);
  assert.deepEqual(newlyOverdue(view([], [], '2026-11-30', { statusOk: false }), '2026-11-28'), []);
  const text = overdueMessage(newlyOverdue(v, '2026-11-29'));
  assert.match(text, /로드맵 넘겨주는 시점이 지났습니다/);
  assert.match(text, /- 11\/29 A→B \*\*E-1\*\* 러너 머지 \(항목 ⬜\) → 풀리는 작업: 기준선/);
  assert.equal(overdueMessage([]), null);
});

test('overduePayload: Actions 알림 본문, 직전 커밋 시각이 없거나 상태 조회 실패면 이유만', () => {
  const ok = { ok: true, prs: [] };
  const r = overduePayload(MD, ok, '2026-11-29T01:00:00Z', { today: '2026-11-30' });
  assert.equal(r.reason, null);
  assert.match(r.text, /\*\*E-1\*\* 러너 머지/);
  assert.ok(!r.text.includes('V-2'), '11/28은 직전 push(11/29) 전에 이미 지났다');
  // UTC 저녁 커밋은 서울로 다음 날이다: 11/28 15:30Z = 11/29 00:30 KST
  assert.ok(!overduePayload(MD, ok, '2026-11-28T15:30:00Z', { today: '2026-11-30' }).text.includes('V-2'));
  assert.deepEqual(overduePayload(MD, ok, '2026-11-30T01:00:00Z', { today: '2026-11-30' }), { text: null, reason: null });
  assert.deepEqual(overduePayload(MD, ok, '', { today: '2026-11-30' }), { text: null, reason: '직전 커밋 시각 없음' });
  // 조회 실패는 failed로 구분한다 (HP-4 AC13: job을 실패시켜 Re-run하게)
  assert.deepEqual(overduePayload(MD, { ok: false, reason: 'gh 없음' }, '2026-11-28T01:00:00Z', { today: '2026-11-30' }), {
    text: null,
    reason: '상태 조회 실패: gh 없음',
    failed: true,
  });
});

test('HP-4 AC13: 조회·전송이 실패하면 job을 실패시키고 Re-run을 안내한다 (#196)', () => {
  const failLookup = overdueOutcome({ text: null, reason: '상태 조회 실패: gh 없음', failed: true, sent: null });
  assert.equal(failLookup.exit, 1);
  assert.match(failLookup.message, /상태 조회 실패: gh 없음.*Re-run으로 다시 보내기/);
  const failSend = overdueOutcome({ text: '⚠️ …', reason: null, sent: false, error: 'HTTP 500' });
  assert.equal(failSend.exit, 1);
  assert.match(failSend.message, /Mattermost 전송 실패 \(HTTP 500\).*Re-run으로 다시 보내기/);
  // 보냄·보낼 것 없음·직전 커밋 없음(새 브랜치)은 성공
  assert.equal(overdueOutcome({ text: '⚠️ …', reason: null, sent: true }).exit, 0);
  assert.deepEqual(overdueOutcome({ text: null, reason: null, sent: null }), { exit: 0, message: '새로 지난 넘겨주는 시점 없음' });
  assert.deepEqual(overdueOutcome({ text: null, reason: '직전 커밋 시각 없음', sent: null }), { exit: 0, message: '알림 없음: 직전 커밋 시각 없음' });
});

test('HP-4 AC13: roadmap.yml은 실패를 삼키지 않고 node가 보낸다, 웹훅이 없으면 건너뛰기는 그대로', () => {
  const yml = readFileSync(new URL('../../.github/workflows/roadmap.yml', import.meta.url), 'utf8');
  assert.doesNotMatch(yml, /continue-on-error: true/);
  assert.match(yml, /node scripts\/roadmap\.mjs --overdue-since "\$BEFORE" --send/);
  assert.match(yml, /if: env\.WEBHOOK == ''/);
});

test('loadView는 PR 조회 결과와 브랜치로 보기를 만든다', () => {
  const { roadmap, view: v } = loadView(MD, { ok: true, prs: [merged(1, 'Roadmap: HP-1')] }, { today: '2026-11-26', branches: ['feature/HP-2-x'] });
  assert.deepEqual(roadmap.errors, []);
  assert.equal(v.byId.get('HP-1').state, 'done');
  assert.equal(v.byId.get('HP-2').state, 'doing');
  const off = loadView(MD, { ok: false, reason: 'x' }, { today: '2026-11-26', branches: [] }).view;
  assert.equal(off.statusOk, false);
  assert.equal(off.reason, 'x');
});

test('날짜는 서울 기준으로 센다 (Actions는 UTC)', () => {
  assert.equal(seoulToday(new Date('2026-11-27T15:30:00Z')), '2026-11-28');
  assert.equal(seoulToday(new Date('2026-11-27T14:59:00Z')), '2026-11-27');
  assert.equal(daysBetween('2026-11-30', '2026-12-02'), 2);
  assert.equal(daysBetween('2026-12-02', '2026-11-30'), -2);
});

test('fetchRoadmapPrs는 실패를 이유와 함께 돌려준다', async () => {
  const fake = (err, stdout = '', stderr = '') => (f, a, o, cb) => cb(err, stdout, stderr);
  assert.deepEqual(await fetchRoadmapPrs({ exec: fake(null, '[{"number":1}]') }), { ok: true, prs: [{ number: 1 }] });
  // 검색 색인(--search)을 쓰지 않는다: 방금 머지한 PR이 늦게 보여 거짓 알림이 나간다 (reviewer)
  let seen;
  await fetchRoadmapPrs({ exec: (f, a, o, cb) => ((seen = a), cb(null, '[]', '')) });
  assert.ok(!seen.includes('--search'));
  assert.deepEqual(seen.slice(0, 4), ['pr', 'list', '--state', 'all']);
  assert.deepEqual(await fetchRoadmapPrs({ exec: fake(null, '[]') }), { ok: true, prs: [] });
  assert.deepEqual(await fetchRoadmapPrs({ exec: fake(Object.assign(new Error('x'), { code: 'ENOENT' })) }), { ok: false, reason: 'gh 없음' });
  assert.deepEqual(await fetchRoadmapPrs({ exec: fake(Object.assign(new Error('x'), { killed: true })), timeout: 4000 }), { ok: false, reason: '4초 안에 응답 없음' });
  assert.deepEqual(await fetchRoadmapPrs({ exec: fake(null, '') }), { ok: false, reason: '응답 형식 오류' });
  assert.deepEqual(await fetchRoadmapPrs({ exec: fake(Object.assign(new Error('x'), { code: 1 }), '', 'HTTP 401\nmore') }), { ok: false, reason: 'gh 실패: HTTP 401' });
});

test('session-start는 로드맵 PR 조회를 autoSync 뒤에 시작하고 배너에 로드맵 줄을 넘긴다 (#67)', () => {
  const src = readFileSync(new URL('../../.claude/hooks/session-start.mjs', import.meta.url), 'utf8');
  const syncAt = src.indexOf('autoSync({');
  assert.ok(syncAt > 0 && src.indexOf('fetchRoadmapPrs(') > syncAt);
  assert.match(src, /roadmapLines,/);
  const banner = sessionBanner({ pc: { id: 'dh-ssafy', owner: '김동환', label: '김동환 교육장' }, branch: 'b', roadmapLines: ['🗺️ 로드맵: x'], myFeature: 'f' });
  assert.deepEqual(banner.split('\n').slice(-2), ['🗺️ 로드맵: x', '내 작업: f']);
});
