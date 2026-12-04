// 주간 /progress 초안과 하네스 지표 (H-1). GitHub·파일 호출 없이 계산하는 부분이다 (scripts/test/weekly.test.mjs).
//  - 진행현황 초안: spec 상태·체크리스트 비율, follow-up 이슈 영역별 집계
//  - 주간 지표: PR별 Codex 재리뷰 횟수·지적 우선순위, PC별 가드 차단·토큰 (아래 "PC별 하네스 지표")
import { CODEX_BOT, requestCount } from './codex.mjs';
import { COMMON_AREA, STALE_DAYS } from './issues.mjs';

const DAY_MS = 86_400_000;

/** spec 머리 표의 상태와 구현 체크리스트 체크 수 */
export function specStatus(md) {
  const text = md || '';
  const m = /^\|\s*상태\s*\|\s*([A-Z]+)(?:\s*\(PR #(\d+)\))?/m.exec(text);
  const checked = (text.match(/^\s*- \[x\]/gim) || []).length;
  const total = checked + (text.match(/^\s*- \[ \]/gm) || []).length;
  return { status: m?.[1] ?? '?', pr: m?.[2] ? Number(m[2]) : null, checked, total };
}

/**
 * follow-up 이슈(--state all) 영역별 집계: 열림, 기간 안에 닫힘, STALE_DAYS일 넘게 열린 번호.
 * 영역 = area:A·area:B·area:common, 라벨이 없으면 '분류 필요'
 */
export function issueWeekStats(issues, since, now = Date.now()) {
  const rows = {};
  for (const i of issues || []) {
    const labels = (i.labels || []).map((l) => l.name);
    const area = labels.find((l) => /^area:/.test(l)) || '분류 필요';
    const r = (rows[area] ||= { open: 0, closed: 0, stale: [] });
    if (i.state === 'OPEN') {
      r.open++;
      if (now - Date.parse(i.createdAt) > STALE_DAYS * DAY_MS) r.stale.push(i.number);
    } else if (i.closedAt && Date.parse(i.closedAt) >= since) r.closed++;
  }
  for (const r of Object.values(rows)) r.stale.sort((a, b) => a - b);
  return rows;
}

export const AREA_ORDER = ['area:A', 'area:B', COMMON_AREA, '분류 필요'];

/** PR 하나의 Codex 지표: 재리뷰 요청 횟수와 인라인 지적(스레드 첫 댓글) 우선순위별 수 */
export function codexStats(issueComments, reviewComments) {
  const findings = {};
  for (const c of reviewComments || []) {
    if (!c.user?.login?.startsWith(CODEX_BOT) || c.in_reply_to_id) continue;
    const pri = /!\[(P\d) Badge\]/.exec(c.body || '')?.[1] ?? '?';
    findings[pri] = (findings[pri] || 0) + 1;
  }
  return { rounds: requestCount(issueComments || []), findings };
}

// ── PC별 하네스 지표 (#140 기간 밖 턴, #181 실행한 PC만 집계) ──
// 가드 차단(.harness/metrics/guard.jsonl)과 토큰(Claude Code transcript)은 PC마다 따로 쌓인다.
// 그래서 PC마다 날짜별 요약(record)을 만들어 GitHub 이슈 하나(METRICS_LABEL)의 PC별 댓글에 올리고(/handoff·weekly.mjs --record),
// weekly.mjs가 모든 PC의 댓글을 모아 기간 안의 날만 더한다. 명령 원문·파일 경로는 남기지 않는다 (공개 저장소, #135).

/** 지표 기록 이슈의 라벨. 닫힌 이슈 하나에 PC마다 댓글 하나 */
export const METRICS_LABEL = 'harness-metrics';
/** 댓글에 남기는 날 수 (weekly 기본 7일, 지난 주와 비교할 여유) */
export const METRICS_KEEP_DAYS = 21;
/** 메인 평균 컨텍스트가 이보다 크면 무거운 세션 (CLAUDE.md 세션 운영) */
export const HEAVY_CTX = 150_000;

/** ms → 서울 기준 YYYY-MM-DD */
export function seoulDay(ms) {
  return new Date(ms + 9 * 3_600_000).toISOString().slice(0, 10);
}

/**
 * 이 PC의 날짜별 요약 (순수 함수). 시각을 모르는 턴·since 전 턴은 뺀다 (#140: 기간 중 재개한 오래된 세션의 지난 턴).
 * sessions: [{ id, main: [turn], subs: [[turn]] }] (turn = common.mjs transcriptUsage 원소), guardLines: guard.jsonl 줄들
 * → { 'YYYY-MM-DD': { guard: { 사유: 수 }, sessions: { id8: { w, t, c } } } }
 *   w = 입력 환산(서브에이전트 포함), t = 메인 턴 수, c = 메인 컨텍스트 합 (평균 = c / t)
 */
export function dayBuckets({ sessions = [], guardLines = [], since = 0 }) {
  const days = {};
  const day = (ms) => (days[seoulDay(ms)] ||= { guard: {}, sessions: {} });
  const weight = (t) => t.input + t.cacheWrite * 1.25 + t.cacheRead * 0.1 + t.output * 5;
  for (const s of sessions) {
    const id = String(s.id).slice(0, 8);
    const add = (t, main) => {
      if (!t.at || t.at < since) return;
      const e = (day(t.at).sessions[id] ||= { w: 0, t: 0, c: 0 });
      e.w += weight(t);
      if (main) {
        e.t++;
        e.c += t.ctx;
      }
    };
    for (const t of s.main || []) add(t, true);
    for (const sub of s.subs || []) for (const t of sub) add(t, false);
  }
  for (const line of guardLines) {
    let o;
    try {
      o = JSON.parse(line);
    } catch {
      continue;
    }
    const at = Date.parse(o?.at ?? '');
    if (!Number.isFinite(at) || at < since) continue;
    const key = String(o.reason || '?').split(/\.(?:\s|$)/)[0];
    const g = day(at).guard;
    g[key] = (g[key] || 0) + 1;
  }
  for (const d of Object.values(days)) for (const e of Object.values(d.sessions)) e.w = Math.round(e.w);
  return days;
}

/**
 * 올려 둔 기록(prev)에 새로 계산한 날(fresh)을 덮어쓰고 keepDays일보다 오래된 날을 지운다 (순수 함수).
 * fresh는 다시 계산한 날 전체를 담으므로 같은 날은 통째로 바꾼다 (transcript가 지워진 옛 날은 prev를 유지)
 */
export function mergeRecord(prev, fresh, { today, keepDays = METRICS_KEEP_DAYS } = {}) {
  const cut = seoulDay(Date.parse(`${today}T00:00:00+09:00`) - (keepDays - 1) * DAY_MS);
  const days = { ...(prev?.days || {}), ...fresh };
  return { days: Object.fromEntries(Object.entries(days).filter(([d]) => d >= cut).sort(([a], [b]) => a.localeCompare(b))) };
}

/**
 * PC별 기록 → 기간(sinceDay 이상 날) 집계 (순수 함수). records: { pcId: { days, updatedAt } }
 * → { rows: [{ pc, updatedAt, guard, byReason, sessions, weighted, heavy }], total: 같은 모양(pc '합계') }
 * 세션은 기간 안 날들을 합쳐 하나로 센다 (여러 날 이어진 세션의 평균 컨텍스트)
 */
export function aggregateMetrics(records, sinceDay) {
  const sum = (pc, list, updatedAt = null) => {
    const reasons = new Map();
    const sessions = new Map();
    for (const days of list) {
      for (const [d, v] of Object.entries(days || {})) {
        if (d < sinceDay) continue;
        for (const [r, n] of Object.entries(v.guard || {})) reasons.set(r, (reasons.get(r) || 0) + n);
        for (const [id, e] of Object.entries(v.sessions || {})) {
          const acc = sessions.get(id) || { w: 0, t: 0, c: 0 };
          sessions.set(id, { w: acc.w + e.w, t: acc.t + e.t, c: acc.c + e.c });
        }
      }
    }
    const all = [...sessions.values()];
    return {
      pc,
      updatedAt,
      guard: [...reasons.values()].reduce((a, b) => a + b, 0),
      byReason: [...reasons].sort((a, b) => b[1] - a[1]),
      sessions: all.filter((e) => e.t > 0).length,
      weighted: all.reduce((a, e) => a + e.w, 0),
      heavy: all.filter((e) => e.t > 0 && e.c / e.t > HEAVY_CTX).length,
    };
  };
  const ids = Object.keys(records || {}).sort();
  const rows = ids.map((pc) => sum(pc, [records[pc].days], records[pc].updatedAt ?? null));
  // 합계는 PC별 값을 더한다 (세션 id는 PC 안에서만 유일하다)
  const total = sum('합계', []);
  for (const r of rows) {
    total.guard += r.guard;
    total.sessions += r.sessions;
    total.weighted += r.weighted;
    total.heavy += r.heavy;
  }
  const reasons = new Map();
  for (const r of rows) for (const [k, n] of r.byReason) reasons.set(k, (reasons.get(k) || 0) + n);
  total.byReason = [...reasons].sort((a, b) => b[1] - a[1]);
  return { rows, total };
}

const MARKER = (pc) => `<!-- harness-metrics: ${pc} -->`;

/** PC 하나의 기록 → 이슈 댓글 본문 */
export function metricsComment(pc, record, updatedAt) {
  return [
    MARKER(pc),
    `하네스 지표 \`${pc}\` · 자동 갱신 ${updatedAt} (\`node scripts/weekly.mjs --record\`, /handoff). 손으로 고치지 않는다.`,
    '',
    '```json',
    JSON.stringify({ pc, updatedAt, days: record.days }),
    '```',
  ].join('\n');
}

/** 댓글 본문 → { pc, updatedAt, days } | null (표시가 없거나 JSON이 깨졌으면 null) */
export function parseMetricsComment(body) {
  const pc = /<!-- harness-metrics: ([\w-]+) -->/.exec(body || '')?.[1];
  const json = /```json\n([\s\S]*?)\n```/.exec(body || '')?.[1];
  if (!pc || !json) return null;
  try {
    const o = JSON.parse(json);
    return o && o.pc === pc && typeof o.days === 'object' ? { pc, updatedAt: o.updatedAt ?? null, days: o.days } : null;
  } catch {
    return null;
  }
}
