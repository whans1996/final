#!/usr/bin/env node
// 주간 /progress 초안과 하네스 지표 (H-1). /progress가 진행현황을 쓰기 전에 사실을 한 번에 모은다.
//   spec 상태·체크리스트 비율, follow-up 이슈 영역별 집계, 기간 안에 머지된 PR과 PR별 Codex 재리뷰·지적,
//   가드 차단(.harness/metrics/guard.jsonl)·토큰(Claude Code 세션)의 PC별 표
// 가드·토큰은 PC마다 따로 쌓인다 (#181). 그래서 PC마다 날짜별 요약을 지표 이슈(라벨 harness-metrics)의 PC별 댓글에 올리고
// (/handoff·이 스크립트를 실행할 때), 표는 모든 PC의 댓글을 모아 기간 안의 날만 더한다. 기간 밖 턴은 빼고 센다 (#140).
//
// 사용법: node scripts/weekly.mjs [--days 7] [--no-record]
//         node scripts/weekly.mjs --record   (이 PC 기록만 올리고 끝낸다. /handoff·handoff.mjs가 부른다)
import { spawnSync } from 'node:child_process';
import { existsSync, readdirSync, statSync } from 'node:fs';
import { basename, join } from 'node:path';
import { ROOT, SHARED_HARNESS_DIR, localPcId, nowStamp, readText, transcriptUsage } from './lib/common.mjs';
import { loadPcs } from './lib/env-check.mjs';
import { claudeProjectDirs } from './lib/lanes.mjs';
import {
  AREA_ORDER,
  METRICS_KEEP_DAYS,
  METRICS_LABEL,
  aggregateMetrics,
  codexStats,
  dayBuckets,
  issueWeekStats,
  mergeRecord,
  metricsComment,
  metricsRecords,
  seoulDay,
  specStatus,
} from './lib/weekly.mjs';

const args = process.argv.slice(2);
const days = Number(args[args.indexOf('--days') + 1]) || 7;
const now = Date.now();
const since = now - days * 86_400_000;
const sinceDay = seoulDay(since); // 지표 날 키(seoulDay)와 같은 기준

const gh = (ghArgs) => {
  const r = spawnSync('gh', ghArgs, { cwd: ROOT, encoding: 'utf8', windowsHide: true, timeout: 30_000, maxBuffer: 64 * 1024 * 1024 });
  if (r.status !== 0) return null;
  try {
    return JSON.parse(r.stdout);
  } catch {
    return null;
  }
};
const ghList = (path) => (gh(['api', '--paginate', '--slurp', `${path}?per_page=100`]) || []).flat();
/** stdin을 주고 성공 여부만 본다 (댓글 본문이 Windows 명령줄 길이 제한을 넘지 않게 --input -로 보낸다) */
const ghOk = (ghArgs, input) => spawnSync('gh', ghArgs, { cwd: ROOT, input, encoding: 'utf8', windowsHide: true, timeout: 30_000 }).status === 0;

// ── PC별 지표 기록 (#140·#181) ──
const today = seoulDay(now);
const keepSince = Date.parse(`${seoulDay(now - (METRICS_KEEP_DAYS - 1) * 86_400_000)}T00:00:00+09:00`);

/** 이 PC의 날짜별 요약: from(기본 남길 기간 METRICS_KEEP_DAYS의 첫날) 뒤에 바뀐 transcript와 가드 기록 */
function localDays(from = keepSince) {
  const sessions = [];
  // 메인 작업 트리와 레인 worktree 세션 (#372)
  for (const projectDir of claudeProjectDirs()) {
    for (const f of readdirSync(projectDir).filter((x) => x.endsWith('.jsonl'))) {
      const path = join(projectDir, f);
      if (statSync(path).mtimeMs < from) continue;
      const subDir = join(projectDir, basename(f, '.jsonl'), 'subagents');
      const subs = existsSync(subDir) ? readdirSync(subDir).filter((x) => x.endsWith('.jsonl')).map((x) => transcriptUsage(join(subDir, x))) : [];
      sessions.push({ id: basename(f, '.jsonl'), main: transcriptUsage(path), subs });
    }
  }
  const guardLines = (readText(join(SHARED_HARNESS_DIR, 'metrics', 'guard.jsonl')) || '').split('\n');
  return dayBuckets({ sessions, guardLines, since: from });
}

/**
 * 지표 이슈 번호 (가장 먼저 만든 것, #349). 없으면 create일 때 라벨·이슈를 만들고 바로 닫고 잠근다 (follow-up 목록·배너에 섞이지 않게).
 * 조회 실패면 null: 실패를 "없음"으로 보고 새로 만들면 기록이 두 이슈로 갈라진다 (reviewer)
 */
function metricsIssue({ create }) {
  const list = gh(['issue', 'list', '--label', METRICS_LABEL, '--state', 'all', '--limit', '20', '--json', 'number']);
  if (list === null) return null;
  if (list.length) return Math.min(...list.map((i) => i.number));
  if (!create) return 0;
  ghOk(['label', 'create', METRICS_LABEL, '--color', 'ededed', '--description', '하네스 지표 PC별 기록 (scripts/weekly.mjs)', '--force']);
  const body =
    'PC마다 가드 차단·토큰 사용의 날짜별 요약을 댓글 하나로 남긴다 (#181). `node scripts/weekly.mjs --record`(/handoff)가 자동으로 고치고, `node scripts/weekly.mjs`(/progress)가 모아 PC별 표를 만든다. 손으로 고치지 않는다.';
  const r = spawnSync('gh', ['issue', 'create', '--title', '하네스 지표 (PC별 자동 기록)', '--label', METRICS_LABEL, '--body', body], {
    cwd: ROOT,
    encoding: 'utf8',
    windowsHide: true,
    timeout: 30_000,
  });
  const n = Number(/\/issues\/(\d+)/.exec(r.stdout || '')?.[1]);
  if (!n) return null;
  ghOk(['issue', 'close', String(n)]);
  // 저장소 협업자(두 사람)만 댓글을 달 수 있게 잠근다. 그래도 읽을 때 작성자를 확인한다 (metricsRecords)
  ghOk(['issue', 'lock', String(n)]);
  return n;
}

/** 모든 PC의 기록 { pcId: { days, updatedAt, commentId } } (조회 실패면 null) */
function remoteRecords(repo, issue) {
  if (!repo || !issue) return issue === 0 ? {} : null;
  const comments = gh(['api', '--paginate', '--slurp', `repos/${repo}/issues/${issue}/comments?per_page=100`]);
  if (!comments) return null;
  return metricsRecords(comments.flat(), loadPcs());
}

/** 이 PC 기록을 새로 계산해 합치고 댓글을 고친다(없으면 단다) → { ok, records, issue, message } */
function recordThisPc() {
  const pc = localPcId();
  const repo = gh(['repo', 'view', '--json', 'nameWithOwner'])?.nameWithOwner;
  const issue = repo ? metricsIssue({ create: Boolean(pc) }) : null;
  const records = remoteRecords(repo, issue);
  if (!pc) return { ok: false, records, issue, message: 'PC 미등록이라 이 PC 기록을 올리지 않음 (node scripts/setup.mjs --pc <id>)' };
  const merged = mergeRecord(records?.[pc], localDays(), { today });
  const updatedAt = nowStamp(new Date(now));
  const local = { ...(records ?? {}), [pc]: { ...merged, updatedAt, commentId: records?.[pc]?.commentId } };
  if (!repo || !issue || !records) return { ok: false, records: local, issue, message: '지표 이슈 조회 실패 (gh) → 이 PC 값만 보인다' };
  const input = JSON.stringify({ body: metricsComment(pc, merged, updatedAt) });
  const id = records[pc]?.commentId;
  const ok = id
    ? ghOk(['api', '-X', 'PATCH', `repos/${repo}/issues/comments/${id}`, '--input', '-'], input)
    : ghOk(['api', '-X', 'POST', `repos/${repo}/issues/${issue}/comments`, '--input', '-'], input);
  return { ok, records: local, issue, message: ok ? `📈 ${pc} 지표 기록을 #${issue}에 올렸습니다` : `⚠️ ${pc} 지표 기록 올리기 실패 (#${issue})` };
}

if (args.includes('--record')) {
  const res = recordThisPc();
  console.log(res.message);
  process.exit(0);
}

const out = [`# 주간 초안 (${sinceDay} ~ ${nowStamp(new Date(now))}, ${days}일)`];

// ── spec ──
const specDir = join(ROOT, 'docs', 'specs');
const specs = readdirSync(specDir)
  .filter((f) => /^[A-Z]+-\d.*\.md$/.test(f)) // F-xx와 로드맵 항목 spec(WP-4·K-3a 등) 모두, _TEMPLATE은 빠진다
  .sort()
  .map((f) => ({ id: f.replace(/^([A-Z]+-\d+[a-z]?).*$/, '$1'), ...specStatus(readText(join(specDir, f))) }));
const byStatus = specs.reduce((m, s) => ({ ...m, [s.status]: [...(m[s.status] || []), s] }), {});
out.push('', `## spec (${specs.length}개)`, '| 상태 | 수 | spec (체크 비율) |', '|---|---|---|');
for (const [status, list] of Object.entries(byStatus)) {
  out.push(`| ${status} | ${list.length} | ${list.map((s) => `${s.id}${status === 'DONE' ? '' : ` (${s.checked}/${s.total})`}`).join(', ')} |`);
}

// ── follow-up 이슈 ──
const issues = gh(['issue', 'list', '--label', 'follow-up', '--state', 'all', '--limit', '1000', '--json', 'number,state,labels,createdAt,closedAt']);
out.push('', '## follow-up 이슈');
if (!issues) out.push('⚠️ 이슈 조회 실패 (gh issue list --label follow-up)');
else {
  const rows = issueWeekStats(issues, since, now);
  out.push(`| 영역 | 열림 | ${days}일 안 닫힘 | 7일 넘음 |`, '|---|---|---|---|');
  for (const area of AREA_ORDER.filter((a) => rows[a])) {
    const r = rows[area];
    out.push(`| ${area} | ${r.open} | ${r.closed} | ${r.stale.length ? `${r.stale.length} (${r.stale.map((n) => `#${n}`).join(', ')})` : '0'} |`);
  }
}

// ── 머지된 PR과 Codex ──
const repo = gh(['repo', 'view', '--json', 'nameWithOwner'])?.nameWithOwner;
const prs = gh(['pr', 'list', '--state', 'merged', '--limit', '100', '--search', `merged:>=${sinceDay}`, '--json', 'number,title,mergedAt,author']) || [];
out.push('', `## 머지된 PR (${prs.length}개)`);
if (prs.length && repo) {
  out.push('| PR | 작성자 | 머지 | Codex 재리뷰 | 지적 |', '|---|---|---|---|---|');
  let rounds = 0;
  const totals = {};
  for (const p of prs.sort((a, b) => a.number - b.number)) {
    const s = codexStats(ghList(`repos/${repo}/issues/${p.number}/comments`), ghList(`repos/${repo}/pulls/${p.number}/comments`));
    rounds += s.rounds;
    for (const [k, v] of Object.entries(s.findings)) totals[k] = (totals[k] || 0) + v;
    const found = Object.entries(s.findings).map(([k, v]) => `${k} ${v}`).join(' · ') || '-';
    out.push(`| #${p.number} ${p.title.slice(0, 50)} | ${p.author?.login || '?'} | ${p.mergedAt.slice(5, 10)} | ${s.rounds} | ${found} |`);
  }
  const all = Object.entries(totals).map(([k, v]) => `${k} ${v}`).join(' · ') || '없음';
  out.push('', `Codex: PR당 재리뷰 평균 ${(rounds / prs.length).toFixed(1)}회 (합 ${rounds}) · 지적 ${all}`);
}

// ── 하네스 지표 (PC별, #181) ──
// 이 PC 기록은 지금 다시 계산해 올리고(--no-record면 올리지 않고 표에만 쓴다), 다른 PC는 마지막으로 올린 값을 쓴다
let res;
if (args.includes('--no-record')) {
  const repo = gh(['repo', 'view', '--json', 'nameWithOwner'])?.nameWithOwner;
  const issue = repo ? metricsIssue({ create: false }) : null;
  const records = remoteRecords(repo, issue);
  const pc = localPcId();
  const mine = pc ? { [pc]: { ...mergeRecord(records?.[pc], localDays(), { today }), updatedAt: `${nowStamp(new Date(now))} (올리지 않음)` } } : {};
  res = { records: { ...(records ?? {}), ...mine }, issue, message: records ? null : '지표 이슈 조회 실패 (gh) → 이 PC 값만 보인다' };
} else res = recordThisPc();
// 요청 기간이 올려 두는 기간(METRICS_KEEP_DAYS)보다 길면 (Codex P2): 이 PC는 로컬 기록을 요청 기간만큼 다시 읽고,
// 다른 PC는 올려 둔 날까지만 있으므로 불완전하다고 알린다
const sinceStart = Date.parse(`${sinceDay}T00:00:00+09:00`);
const beyondKeep = sinceStart < keepSince;
const thisPc = localPcId();
if (beyondKeep && thisPc && res.records?.[thisPc]) {
  const longer = mergeRecord(res.records[thisPc], localDays(sinceStart), { today, keepDays: days + 1 });
  res.records[thisPc] = { ...res.records[thisPc], days: longer.days };
}
const { rows, total } = aggregateMetrics(res.records ?? {}, sinceDay);
const m = (n) => `${(n / 1_000_000).toFixed(1)}M`;
out.push('', `## 하네스 지표 (PC별${res.issue ? `, 지표 이슈 #${res.issue}` : ''}, ${sinceDay} 00:00(서울)부터 · 기간 밖 턴 제외)`);
if (res.message && !res.message.startsWith('📈')) out.push(`- ⚠️ ${res.message.replace(/^⚠️ /, '')}`);
if (beyondKeep) {
  out.push(`- ⚠️ 요청 기간(${days}일)이 지표 이슈에 남기는 ${METRICS_KEEP_DAYS}일보다 길다: ${thisPc ?? '이 PC'}는 로컬 기록 전체를, 다른 PC는 최근 ${METRICS_KEEP_DAYS}일만 센다 (불완전한 합계)`);
}
out.push('| PC | 마지막 기록 | 가드 차단 | 세션 | 입력 환산 (서브에이전트 포함) | 메인 평균 150k 넘은 세션 |', '|---|---|---|---|---|---|');
for (const r of [...rows, total]) {
  out.push(`| ${r.pc} | ${r.updatedAt ?? '-'} | ${r.guard} | ${r.sessions} | ${m(r.weighted)} | ${r.heavy} |`);
}
if (total.byReason.length) out.push(`- 가드 사유: ${total.byReason.map(([r, n]) => `${r} ${n}`).join(' · ')}`);
// 기록이 없거나 기간 시작 전에 멈춘 PC는 합계에서 빠져 있다
const stale = Object.keys(loadPcs()).filter((id) => !res.records?.[id] || String(res.records[id].updatedAt ?? '').slice(0, 10) < sinceDay);
if (stale.length) out.push(`- ⚠️ 기간 안 기록 없는 PC: ${stale.join(', ')} (그 PC에서 /handoff 또는 node scripts/weekly.mjs --record 뒤 합계에 들어간다)`);

console.log(out.join('\n'));
