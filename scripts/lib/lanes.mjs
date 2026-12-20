// 동시 세션 레인 (#372, 기획서 7.8절 18): 같은 사람이 worktree 여러 개에서 Claude 세션을 동시에 돌린다.
// 레인 = 메인 작업 트리가 아닌 worktree 하나 (.claude/worktrees/<레인>). 레인마다 NOW 파일(NOW-<key>.<레인>.md)·포트(.harness/lane.json)를 나눈다.
// 목록은 git을 띄우지 않고 공용 .git/worktrees를 읽는다 (상태 표시줄·세션 시작 hook이 쓴다). 순수 함수는 scripts/test/lanes.test.mjs.
import { spawnSync } from 'node:child_process';
import { existsSync, readdirSync } from 'node:fs';
import { homedir } from 'node:os';
import { basename, join, resolve } from 'node:path';
import { MAIN_ROOT, git, laneOf, readLane, readText } from './common.mjs';

/** 레인 worktree를 두는 곳 (메인 작업 트리 기준). Claude Code EnterWorktree도 이 아래만 옮겨 갈 수 있다 */
export const LANES_DIR_REL = '.claude/worktrees';

/**
 * 동시 세션 상한 (메인 작업 트리 포함). 기획서 7.8절 18: worktree 세션 2개로 시작하고 12/08 중간 점검에서 늦으면 3개로 늘린다.
 * 늘리기로 하면 이 값을 바꾸는 하네스 PR을 낸다 (결정로그에 남긴다)
 */
export const MAX_SESSIONS = 8; // 12-20 3 → 8 (UX-8a·b·c 레인 셋을 동시에, 기획서 7.8절 44). 12-15 2 → 3 (NU-1d~h, 7.8절 43)

/** 레인 번호 slot의 dev 서버 포트 (메인 0 = BE 8080·FE 5173) */
export const BASE_PORTS = Object.freeze({ be: 8080, fe: 5173 });
export const portsOf = (slot) => ({ be: BASE_PORTS.be + slot, fe: BASE_PORTS.fe + slot });

/**
 * GitHub에서 그 브랜치(head)의 머지된 PR 중 head 커밋이 tip인 것이 있는지. gh 실패면 false.
 * 머지 뒤 같은 브랜치에 커밋을 더 올려 이어 가면(PR②) 그 커밋은 머지되지 않았으므로 PR 머지 사실만으로 보지 않는다 (#375 Codex)
 */
export function ghPrMerged(branch, tip, cwd = MAIN_ROOT) {
  const r = spawnSync('gh', ['pr', 'list', '--head', branch, '--state', 'merged', '--json', 'headRefOid', '--limit', '20'], { cwd, encoding: 'utf8', windowsHide: true, timeout: 15000 });
  try {
    return r.status === 0 && JSON.parse(r.stdout || '[]').some((p) => p.headRefOid === tip);
  } catch {
    return false;
  }
}

/**
 * branch의 변경이 base에 모두 들어갔는지 (lane.mjs done·prune, #375 Codex). squash 머지는 조상이 아니므로
 * ① 조상(일반 머지) ② branch를 base에 합쳐도 base 트리가 그대로(squash 직후) ③ 지금 tip을 head로 한 PR이 GitHub에서 머지됨(squash 뒤 develop이 같은 파일을 더 고친 경우) 순으로 본다.
 * prMerged(branch, tip): ③ 판정 (테스트가 바꾼다)
 */
export function branchMergedInto(branch, base, cwd = MAIN_ROOT, { prMerged = (b, tip) => ghPrMerged(b.replace(/^origin\//, ''), tip, cwd) } = {}) {
  const at = (args) => git(args, { cwd });
  const tip = at(['rev-parse', '--verify', '-q', `${branch}^{commit}`]);
  if (!tip.ok) return false;
  if (at(['merge-base', '--is-ancestor', branch, base]).ok) return true;
  const merged = at(['merge-tree', '--write-tree', base, branch]);
  const baseTree = at(['rev-parse', `${base}^{tree}`]);
  if (merged.ok && baseTree.ok && merged.out.split('\n')[0].trim() === baseTree.out.trim()) return true;
  return Boolean(prMerged(branch, tip.out.trim()));
}

/**
 * 레인의 로컬 DB 이름 (#372 reviewer): 두 레인이 같은 `vibenote` DB에 서로 모르는 V 파일을 올리면 flyway_schema_history가 섞여
 * 뒤에 뜬 쪽이 validate에 실패한다. 그래서 레인마다 vibenote_<레인>을 쓴다 (bootRun이 createDatabaseIfNotExist로 만든다).
 * backend/build.gradle bootRun이 같은 규칙을 쓴다 (lane.json db가 있으면 그 값)
 */
export const LANE_DB_GRANT = "GRANT ALL PRIVILEGES ON `vibenote\\_%`.* TO 'vibenote'@'localhost';";
export const laneDbName = (lane) => `vibenote_${String(lane).replace(/[^A-Za-z0-9]/g, '_')}`;

/** git 디렉터리의 HEAD → 브랜치 이름 (detached·읽기 실패면 null) */
function branchOfGitDir(gitDir) {
  return /^ref:\s*refs\/heads\/(.+)$/m.exec(readText(join(gitDir, 'HEAD')) ?? '')?.[1]?.trim() ?? null;
}

/**
 * 이 PC의 작업 트리 목록 → [{ root, lane, branch, slot, ports, main }] (메인이 맨 앞).
 * 레인의 slot·ports는 .harness/lane.json 것이고, lane.mjs로 만들지 않은 worktree는 null이다.
 * 지워진 폴더(git worktree prune 대상)는 뺀다.
 * Claude Code가 서브에이전트 격리(isolation: worktree)로 만드는 `agent-*` worktree는 세션이 아니므로 기본으로 뺀다 (#372 reviewer:
 * 그동안 상한·후보 판정이 막혔다). 가드처럼 모든 트리가 필요하면 { agents: true }
 */
export const isAgentTree = (root) => /^agent-/i.test(basename(root));
export function listTrees(mainRoot = MAIN_ROOT, { agents = false } = {}) {
  const trees = [{ root: mainRoot, lane: null, branch: branchOfGitDir(join(mainRoot, '.git')), slot: 0, ports: portsOf(0), main: true }];
  const dir = join(mainRoot, '.git', 'worktrees');
  let names = [];
  try {
    names = readdirSync(dir);
  } catch {
    return trees;
  }
  for (const name of names) {
    const gitDir = join(dir, name);
    const pointer = readText(join(gitDir, 'gitdir'))?.trim();
    if (!pointer) continue;
    const root = resolve(pointer, '..');
    if (!existsSync(join(root, '.git'))) continue;
    if (!agents && isAgentTree(root)) continue;
    const meta = readLane(root);
    trees.push({ root, lane: laneOf(root), branch: branchOfGitDir(gitDir), slot: meta?.slot ?? null, ports: meta?.ports ?? null, main: false });
  }
  return trees;
}

/**
 * 이 저장소의 Claude Code transcript 폴더들 (토큰 집계 token-report·weekly). Claude Code는 세션을 연 폴더 경로의 영문·숫자 밖 문자를 '-'로 바꾼
 * 폴더에 transcript를 둔다. 레인 세션(.claude/worktrees/<레인>)은 "<메인>--claude-worktrees-<레인>" 폴더다 (#372). 있는 것만, 메인이 맨 앞
 */
export function claudeProjectDirs({ home = homedir(), mainRoot = MAIN_ROOT } = {}) {
  const base = join(home, '.claude', 'projects');
  const main = mainRoot.replace(/[^A-Za-z0-9]/g, '-');
  let names = [];
  try {
    names = readdirSync(base);
  } catch {
    return [];
  }
  return names
    .filter((n) => n === main || n.startsWith(`${main}--claude-worktrees-`))
    .sort((a, b) => (a === main ? -1 : b === main ? 1 : a.localeCompare(b)))
    .map((n) => join(base, n));
}

/** 아직 쓰지 않은 가장 작은 레인 번호 (1부터) */
export function nextSlot(trees) {
  const used = new Set(trees.map((t) => t.slot).filter((s) => Number.isInteger(s)));
  let slot = 1;
  while (used.has(slot)) slot++;
  return slot;
}

/** 이 작업 트리의 dev 서버 포트 (레인이 아니면 기본 포트) */
export function lanePorts(root) {
  const p = readLane(root)?.ports;
  return Number.isInteger(p?.be) && Number.isInteger(p?.fe) ? p : portsOf(0);
}

/** 항목 ID → 레인 이름 기본값 (WP-4 → wp-4, F-26b2 → f-26b2) */
export const laneNameFor = (id) =>
  String(id ?? '')
    .toLowerCase()
    .replace(/[^a-z0-9-]+/g, '-')
    .replace(/^-+|-+$/g, '')
    .slice(0, 24);

/**
 * 동시 레인으로 띄울 만한 내 로드맵 항목 (순수 함수, 최대 limit개).
 * - 내 미완료 항목 중 의존이 끝났고(view.statusOk일 때) 시작일이 오늘 + horizonDays 안인 것
 * - 이미 이 PC의 작업 트리에서 열린 브랜치의 항목은 뺀다
 * - doing(원격 브랜치·열린 PR이 있음)은 "이어 가기"로 표시한다 (다른 PC에서 시작한 레인)
 * → [{ id, track, start, end, model, task, resume, branches }]
 */
export function laneCandidates(view, key, { trees = [], today = view?.today, horizonDays = 2, limit = 3, branchMatches } = {}) {
  if (!view || !key) return [];
  const limitDay = addDays(today, horizonDays);
  const open = trees.map((t) => t.branch).filter(Boolean);
  const matches = branchMatches ?? ((b, id) => String(b).toLowerCase().split('/').some((p) => p === id.toLowerCase() || p.startsWith(`${id.toLowerCase()}-`)));
  return view.items
    .filter((i) => i.owners.includes(key) && i.state !== 'done' && i.state !== 'unknown')
    .filter((i) => !view.statusOk || i.deps.every((d) => view.byId.get(d)?.state === 'done'))
    .filter((i) => !i.start || !limitDay || i.start <= limitDay)
    .filter((i) => !open.some((b) => matches(b, i.id)))
    .sort((a, b) => (a.start ?? '').localeCompare(b.start ?? '') || a.order - b.order)
    .slice(0, limit)
    .map((i) => ({ id: i.id, track: i.track, start: i.start, end: i.end, model: i.model, task: i.task ?? '', resume: i.state === 'doing', branches: i.branches ?? [] }));
}

function addDays(day, n) {
  if (!day) return null;
  const d = new Date(`${day}T00:00:00Z`);
  d.setUTCDate(d.getUTCDate() + n);
  return d.toISOString().slice(0, 10);
}

/** 세션 수 한 줄 (상태 표시줄·배너): "🧵 wp-4 · 2/2" — 메인이면 레인 이름 대신 "메인" */
export function sessionsLine(trees, lane, max = MAX_SESSIONS) {
  const n = trees.length;
  return `🧵 ${lane ?? '메인'} ${n}/${max}${n > max ? ' ⚠️ 상한 초과' : ''}`;
}

/**
 * 세션 시작 hook의 동시 세션 블록 (순수 함수, #372). 작업 트리가 하나뿐이고 후보도 없으면 { context: null, banner: [] }.
 * trees: listTrees(), here: 이 세션 레인(메인 null), features: 작업 트리 root → 그 트리 NOW의 "현재 기능" 첫 줄,
 * candidates: laneCandidates() (상한에 닿았으면 보이지 않는다)
 * → { context: 모델에 줄 마크다운, banner: 사람 배너 줄들 }
 */
export function sessionsBlock({ trees = [], here = null, features = new Map(), candidates = [], max = MAX_SESSIONS }) {
  const room = trees.length < max;
  const offer = room ? candidates : [];
  if (trees.length <= 1 && !offer.length) return { context: null, banner: [] };
  const cut = (t, n) => (t.length > n ? `${t.slice(0, n - 1)}…` : t);
  const lines = trees.map((t) => {
    const me = (t.lane ?? null) === here ? ' ← 이 세션' : '';
    const ports = t.ports ? ` · BE :${t.ports.be} · FE :${t.ports.fe}` : ' · 포트 미등록(그 폴더에서 node scripts/lane.mjs init)';
    const feature = features.get(t.root);
    return `- ${t.main ? '메인' : `레인 ${t.lane}`} · ${t.branch ?? '(detached)'}${ports}${me}${feature ? `\n  ${cut(feature, 140)}` : ''}`;
  });
  const out = [`## 🧵 동시 세션 (이 PC 작업 트리 ${trees.length}/${max}, #372)`, ...lines];
  if (trees.length > 1) {
    out.push(
      '- 다른 세션의 작업 트리·NOW 파일은 고치지 않는다 (가드가 막는다). 메인 작업 트리에서 `git switch`, 다른 작업 트리로 `cd` 하지 않는다 (다른 세션의 브랜치가 바뀌거나 hook이 그 트리 기준으로 돈다). 레인에서 `npm install` 하지 않는다 (node_modules가 메인 것)',
      '- 마이그레이션 번호는 `node scripts/next-migration.mjs`, openapi.json·로드맵·결정로그 충돌은 먼저 머지되는 쪽 기준으로 나중 PR이 `git merge origin/develop`으로 푼다',
    );
  }
  if (trees.length > max) out.push(`- ⚠️ 상한 ${max}개를 넘었다. 끝난 레인은 \`node scripts/lane.mjs done <레인>\`으로 정리한다`);
  if (offer.length) {
    out.push('- 동시에 띄울 만한 내 항목 (의존 끝남·2일 안에 시작):');
    for (const c of offer) out.push(`  - ${c.id} [${c.track}] ${c.start ?? '?'}~${c.end ?? '?'} · ${c.model || '모델 ?'}${c.resume ? ' · 🔁 브랜치 있음' : ''} · ${cut(c.task, 90)}`);
    out.push(
      '- 띄우기는 **사람 승인 뒤에만** 한다: /pickup 보고 끝에 AskUserQuestion으로 "레인을 만들어 동시 세션을 띄울까요?"를 묻고(지금 항목과 파일이 겹치면 권하지 않는다), 승인받은 항목만 `node scripts/lane.mjs new <ID> --open`을 실행한다 (권한 프롬프트가 한 번 더 뜬다)',
    );
  }
  const banner = [];
  if (trees.length > 1 || here) banner.push(sessionsLine(trees, here, max));
  if (offer.length) banner.push(`🧵 동시 레인 후보: ${offer.map((c) => c.id).join(', ')} (승인 뒤 node scripts/lane.mjs new <ID> --open)`);
  return { context: out.join('\n'), banner };
}
