// 주간 /progress 초안과 하네스 지표 (H-1)
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { aggregateMetrics, codexStats, dayBuckets, issueWeekStats, mergeRecord, metricsComment, metricsRecords, parseMetricsComment, seoulDay, specStatus } from '../lib/weekly.mjs';

test('spec 상태와 체크리스트 비율', () => {
  const md = '# F-21a\n| 항목 | 값 |\n|---|---|\n| 상태 | DONE (PR #118) <!-- DRAFT → … --> |\n\n- [x] 브랜치\n- [X] 테스트\n  - [ ] 하위 항목\n';
  assert.deepEqual(specStatus(md), { status: 'DONE', pr: 118, checked: 2, total: 3 });
  assert.deepEqual(specStatus('| 상태 | APPROVED |'), { status: 'APPROVED', pr: null, checked: 0, total: 0 });
  assert.equal(specStatus('').status, '?');
});

test('follow-up 이슈 영역별: 열림·기간 안 닫힘·7일 넘음', () => {
  const now = Date.parse('2026-11-25T00:00:00Z');
  const since = Date.parse('2026-11-18T00:00:00Z');
  const issue = (number, area, state, createdAt, closedAt) => ({
    number,
    state,
    createdAt,
    closedAt,
    labels: [{ name: 'follow-up' }, ...(area ? [{ name: area }] : [])],
  });
  const rows = issueWeekStats(
    [
      issue(24, 'area:A', 'OPEN', '2026-11-17T00:00:00Z'),
      issue(121, 'area:A', 'OPEN', '2026-11-24T00:00:00Z'),
      issue(90, 'area:A', 'CLOSED', '2026-11-10T00:00:00Z', '2026-11-20T00:00:00Z'),
      issue(80, 'area:A', 'CLOSED', '2026-11-01T00:00:00Z', '2026-11-10T00:00:00Z'),
      issue(29, 'area:common', 'OPEN', '2026-11-19T00:00:00Z'),
      issue(5, null, 'OPEN', '2026-11-24T00:00:00Z'),
    ],
    since,
    now,
  );
  assert.deepEqual(rows['area:A'], { open: 2, closed: 1, stale: [24] });
  assert.deepEqual(rows['area:common'], { open: 1, closed: 0, stale: [] });
  assert.deepEqual(rows['분류 필요'], { open: 1, closed: 0, stale: [] });
});

test('Codex: 재리뷰 횟수와 스레드 첫 지적의 우선순위', () => {
  const sha = (c) => c.repeat(40);
  const issueComments = [
    { user: { login: 'whans1996' }, body: `@codex review\n<!-- codex-review-request: ${sha('a')} -->` },
    { user: { login: 'whans1996' }, body: `@codex review\n<!-- codex-review-request: ${sha('b')} -->` },
    { user: { login: 'whans1996' }, body: `@codex review\n<!-- codex-review-request: ${sha('b')} -->\n<!-- codex-review-retry: ${sha('b')} -->` },
  ];
  const bot = { login: 'chatgpt-codex-connector[bot]' };
  const reviewComments = [
    { user: bot, body: '**<sub><sub>![P1 Badge](x)</sub></sub> a**' },
    { user: bot, body: '**<sub><sub>![P2 Badge](x)</sub></sub> b**' },
    { user: bot, body: '**<sub><sub>![P2 Badge](x)</sub></sub> c**' },
    { user: bot, body: '답글', in_reply_to_id: 1 },
    { user: { login: 'whans1996' }, body: '#130으로 이관' },
  ];
  assert.deepEqual(codexStats(issueComments, reviewComments), { rounds: 2, findings: { P1: 1, P2: 2 } });
});

test('가드 차단: 기간 안의 것만 날짜별·사유별로 (첫 문장, 깨진 줄은 건너뜀)', () => {
  const since = Date.parse('2026-11-18T00:00:00Z');
  const guardLines = [
    JSON.stringify({ at: '2026-11-20T00:00:00Z', reason: '강제 push는 금지입니다. 다른 PC…' }),
    JSON.stringify({ at: '2026-11-20T01:00:00Z', reason: '강제 push는 금지입니다. 다른 PC…' }),
    JSON.stringify({ at: '2026-11-22T00:00:00Z', reason: '.env 파일 내용을 읽을 수 없습니다. 필요한…' }),
    JSON.stringify({ at: '2026-11-10T00:00:00Z', reason: '오래된 것.' }),
    '깨진 줄',
  ];
  const days = dayBuckets({ guardLines, since });
  assert.deepEqual(Object.keys(days), ['2026-11-20', '2026-11-22']);
  assert.deepEqual(days['2026-11-20'].guard, { '강제 push는 금지입니다': 2 });
  assert.deepEqual(days['2026-11-22'].guard, { '.env 파일 내용을 읽을 수 없습니다': 1 });
});

// transcriptUsage 원소 모양의 턴
const turn = (iso, ctx, { output = 0 } = {}) => ({ at: iso ? Date.parse(iso) : null, input: ctx, cacheWrite: 0, cacheRead: 0, output, ctx, model: 'm', id: iso });

test('#140 토큰: 기간 전 턴·시각 모르는 턴은 빼고, 서울 날짜로 나누며 서브에이전트는 입력 환산에만 더한다', () => {
  const since = Date.parse('2026-11-18T00:00:00+09:00');
  const days = dayBuckets({
    since,
    sessions: [
      {
        id: 'abcdef1234-old-resumed',
        // 30일 전 100만 토큰 턴은 기간 중 재개해도 세지 않는다 (#140 재현)
        main: [turn('2026-10-19T00:00:00Z', 1_000_000), turn('2026-11-18T14:59:00Z', 100_000), turn('2026-11-18T15:00:00Z', 200_000), turn(null, 5)],
        subs: [[turn('2026-11-18T16:00:00Z', 10, { output: 2 })]],
      },
    ],
  });
  // 11-18T15:00Z = 서울 11-19 00:00
  assert.deepEqual(days['2026-11-18'].sessions, { abcdef12: { w: 100_000, t: 1, c: 100_000 } });
  assert.deepEqual(days['2026-11-19'].sessions, { abcdef12: { w: 200_020, t: 1, c: 200_000 } });
  assert.equal(Object.keys(days).length, 2);
  assert.equal(seoulDay(Date.parse('2026-11-18T15:00:00Z')), '2026-11-19');
});

test('#181 PC별 기록: 같은 날은 새 값으로 바꾸고 남길 기간 밖 날은 지운다', () => {
  const prev = { days: { '2026-11-01': { guard: { a: 1 }, sessions: {} }, '2026-11-20': { guard: { old: 9 }, sessions: {} }, '2026-11-21': { guard: { k: 1 }, sessions: {} } } };
  const fresh = { '2026-11-21': { guard: { k: 2 }, sessions: {} }, '2026-11-22': { guard: {}, sessions: {} } };
  const merged = mergeRecord(prev, fresh, { today: '2026-11-22', keepDays: 21 });
  assert.deepEqual(Object.keys(merged.days), ['2026-11-20', '2026-11-21', '2026-11-22']);
  assert.deepEqual(merged.days['2026-11-21'].guard, { k: 2 });
  // transcript가 지워진 옛 날(11-20)은 올려 둔 값을 유지한다
  assert.deepEqual(merged.days['2026-11-20'].guard, { old: 9 });
  assert.deepEqual(mergeRecord(null, fresh, { today: '2026-11-22' }).days, fresh);
  // 같은 PC의 다른 체크아웃(worktree)이 올린 세션은 남기고 같은 세션만 바꾼다, 가드는 큰 값 (다시 올려도 두 번 세지 않음)
  const a = { '2026-11-22': { guard: { push: 1 }, sessions: { s1: { w: 1, t: 1, c: 1 } } } };
  const b = { '2026-11-22': { guard: { push: 1, env: 1 }, sessions: { s2: { w: 2, t: 1, c: 2 } } } };
  const both = mergeRecord(mergeRecord(null, a, { today: '2026-11-22' }), b, { today: '2026-11-22' });
  assert.deepEqual(both.days['2026-11-22'], { guard: { push: 1, env: 1 }, sessions: { s1: { w: 1, t: 1, c: 1 }, s2: { w: 2, t: 1, c: 2 } } });
  const again = mergeRecord(both, { '2026-11-22': { guard: { push: 1 }, sessions: { s1: { w: 5, t: 2, c: 3 } } } }, { today: '2026-11-22' });
  assert.deepEqual(again.days['2026-11-22'].sessions.s1, { w: 5, t: 2, c: 3 });
  assert.deepEqual(again.days['2026-11-22'].guard, { push: 1, env: 1 });
});

test('#181 집계: PC마다 기간 안 날만 더하고, 여러 날 이어진 세션은 하나로 세어 평균 컨텍스트를 본다', () => {
  const s = (w, t, c) => ({ w, t, c });
  const records = {
    'dh-home': {
      updatedAt: '2026-11-25 10:00',
      days: {
        '2026-11-17': { guard: { 오래됨: 5 }, sessions: { old: s(999, 1, 1) } },
        '2026-11-20': { guard: { 'push 금지': 1 }, sessions: { a: s(100, 1, 100_000), sub: s(50, 0, 0) } },
        '2026-11-21': { guard: {}, sessions: { a: s(300, 1, 300_000) } },
      },
    },
    'js-home': { updatedAt: '2026-11-24 09:00', days: { '2026-11-21': { guard: { 'push 금지': 2, '.env 읽기': 1 }, sessions: { a: s(10, 2, 20_000) } } } },
  };
  const { rows, total } = aggregateMetrics(records, '2026-11-18');
  assert.deepEqual(rows[0], { pc: 'dh-home', updatedAt: '2026-11-25 10:00', guard: 1, byReason: [['push 금지', 1]], sessions: 1, weighted: 450, heavy: 1 });
  assert.equal(rows[1].pc, 'js-home');
  assert.equal(rows[1].heavy, 0);
  assert.deepEqual(
    { guard: total.guard, sessions: total.sessions, weighted: total.weighted, heavy: total.heavy, byReason: total.byReason },
    { guard: 4, sessions: 2, weighted: 460, heavy: 1, byReason: [['push 금지', 3], ['.env 읽기', 1]] },
  );
  assert.deepEqual(aggregateMetrics({}, '2026-11-18').total.sessions, 0);
});

test('#181 댓글: PC 표시와 JSON을 왕복하고, 표시가 없거나 깨졌으면 null', () => {
  const rec = { days: { '2026-11-21': { guard: { x: 1 }, sessions: { a: { w: 1, t: 1, c: 1 } } } } };
  const body = metricsComment('dh-home', rec, '2026-11-21 10:00');
  assert.match(body, /^<!-- harness-metrics: dh-home -->\n/);
  assert.deepEqual(parseMetricsComment(body), { pc: 'dh-home', updatedAt: '2026-11-21 10:00', days: rec.days });
  assert.equal(parseMetricsComment('그냥 댓글'), null);
  assert.equal(parseMetricsComment('<!-- harness-metrics: dh-home -->\n```json\n{깨짐\n```'), null);
  // 다른 PC 이름으로 바꿔 쓴 JSON은 믿지 않는다
  assert.equal(parseMetricsComment(body.replace('"pc":"dh-home"', '"pc":"js-home"')), null);
});

test('#181 댓글 모으기: 그 PC의 GitHub 계정이 쓴 댓글만 받는다 (공개 이슈 위조 방지, reviewer)', () => {
  const pcs = { 'dh-home': { github: 'whans1996' }, 'js-home': { github: 'JoonseobKim' } };
  const rec = { days: { '2026-11-21': { guard: {}, sessions: {} } } };
  const c = (id, login, pc) => ({ id, user: { login }, body: metricsComment(pc, rec, '2026-11-21 10:00') });
  const out = metricsRecords([c(1, 'stranger', 'dh-home'), c(2, 'whans1996', 'dh-home'), c(3, 'WHANS1996', 'dh-home'), c(4, 'joonseobkim', 'js-home'), c(5, 'whans1996', 'js-home'), c(6, 'x', 'unknown-pc')], pcs);
  assert.deepEqual(Object.keys(out).sort(), ['dh-home', 'js-home']);
  // 위조 댓글(1)은 건너뛰고 그 PC 계정의 첫 댓글을 쓴다 (고칠 댓글 id)
  assert.equal(out['dh-home'].commentId, 2);
  assert.equal(out['js-home'].commentId, 4);
  assert.deepEqual(metricsRecords(null, pcs), {});
});
