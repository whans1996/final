// 하네스 스크립트와 Claude Code hooks가 함께 쓰는 유틸리티
import { spawnSync } from 'node:child_process';
import { closeSync, existsSync, fstatSync, openSync, readFileSync, readSync, statSync } from 'node:fs';
import { basename, dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

/** 이 파일이 있는 저장소 (scripts/lib 기준 두 단계 위) */
export const REPO_ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..', '..');
/** VIBENOTE_ROOT를 받는 스크립트: Claude Code hook(.claude/hooks/*.mjs)만 */
const CLAUDE_HOOK_SCRIPT = /[\\/]\.claude[\\/]hooks[\\/][^\\/]+\.mjs$/;

/**
 * 저장소 루트. Claude Code hook 스크립트로 띄웠고 VIBENOTE_ROOT가 있을 때만 그 폴더다 (#229: hook 통합 테스트가 임시 저장소에서 띄워
 * 실제 저장소의 .harness를 건드리지 않게 한다). git hook(.githooks)·verify·handoff 같은 다른 진입점은 이 값을 무시한다:
 * git hook은 git을 부른 명령의 환경을 받으므로, 받으면 `VIBENOTE_ROOT=<다른 클론> git commit`으로 비밀값·보호 브랜치 검사를 피할 수 있다 (reviewer)
 */
export function rootFor(env = process.env, script = process.argv[1] ?? '') {
  return env.VIBENOTE_ROOT && CLAUDE_HOOK_SCRIPT.test(script) ? resolve(env.VIBENOTE_ROOT) : REPO_ROOT;
}
export const ROOT = rootFor();

// ── 동시 세션 레인 (#372) ──
// 같은 사람이 worktree 여러 개에서 세션을 동시에 돌린다 (기획서 7.8절 18). 메인 작업 트리가 아닌 worktree 하나가 레인 하나다.
// 레인 이름은 .harness/lane.json의 name(없으면 폴더 이름)이고 NOW 파일·포트를 레인마다 나눈다. 여기는 git을 띄우지 않고 파일만 읽는다
// (상태 표시줄·hook은 매번 돈다).

/** dir에서 위로 올라가며 .git이 있는 작업 트리 루트. 없으면 null */
export function treeRootOf(dir) {
  if (!dir) return null;
  let d = resolve(dir);
  for (;;) {
    if (existsSync(join(d, '.git'))) return d;
    const up = dirname(d);
    if (up === d) return null;
    d = up;
  }
}

/**
 * 작업 트리 root의 git 위치 { root, gitDir, commonDir, main, linked } (git을 띄우지 않는다). 읽지 못하면 null.
 * linked: git worktree add로 만든 작업 트리 (.git이 파일). main: 공용 .git을 가진 메인 작업 트리
 */
export function treeGitInfo(root) {
  try {
    const dotGit = join(root, '.git');
    if (statSync(dotGit).isDirectory()) return { root, gitDir: dotGit, commonDir: dotGit, main: root, linked: false };
    const pointer = /^gitdir:\s*(.+)$/m.exec(readFileSync(dotGit, 'utf8'))?.[1]?.trim();
    if (!pointer) return null;
    const gitDir = resolve(root, pointer);
    const commonDir = resolve(gitDir, readFileSync(join(gitDir, 'commondir'), 'utf8').trim());
    // git worktree add로 등록된 트리만 인정한다 (#372 reviewer): git 디렉터리가 공용 .git/worktrees 바로 아래이고, 그 gitdir 파일이
    // 이 트리의 .git을 되가리켜야 한다. 아무 폴더에 .git 파일만 위조해 레인을 가리키면 run.mjs가 그 폴더의 hook을 실행하게 된다
    if (!samePath(dirname(gitDir), join(commonDir, 'worktrees'))) return null;
    const back = readFileSync(join(gitDir, 'gitdir'), 'utf8').trim();
    if (!samePath(resolve(gitDir, back), dotGit)) return null;
    return { root, gitDir, commonDir, main: dirname(commonDir), linked: true };
  } catch {
    return null;
  }
}

/** 경로 비교 (Windows는 대소문자 무시, 끝 구분자 무시) */
export function samePath(a, b) {
  const norm = (p) => resolve(p).replace(/[\\/]+$/, '');
  return process.platform === 'win32' ? norm(a).toLowerCase() === norm(b).toLowerCase() : norm(a) === norm(b);
}

/** 이 작업 트리가 속한 메인 작업 트리 (worktree가 아니면 ROOT) */
export const MAIN_ROOT = treeGitInfo(ROOT)?.main ?? ROOT;
/** PC 등록(pc.json)·전체 점검·가드 지표처럼 PC에 하나인 로컬 상태는 메인 작업 트리의 .harness에 둔다 */
export const SHARED_HARNESS_DIR = join(MAIN_ROOT, '.harness');

/** 레인 이름 형식: 소문자·숫자·하이픈 24자 (NOW 파일 이름·폴더 이름에 쓴다) */
export const LANE_RE = /^[a-z0-9][a-z0-9-]{0,23}$/;
/** 아무 문자열 → 레인 이름 (WP-4 → wp-4). 만들 수 없으면 null */
export function laneSlug(text) {
  const s = String(text ?? '')
    .toLowerCase()
    .replace(/[^a-z0-9-]+/g, '-')
    .replace(/^-+|-+$/g, '')
    .slice(0, 24)
    .replace(/-+$/, '');
  return LANE_RE.test(s) ? s : null;
}

/** 레인 정보 파일 (.harness/lane.json: { name, slot, ports: { be, fe }, branch, roadmapId, createdAt }) */
export const laneFileOf = (root) => join(root, '.harness', 'lane.json');
export function readLane(root = ROOT) {
  try {
    return JSON.parse(readFileSync(laneFileOf(root), 'utf8'));
  } catch {
    return null;
  }
}

/** 작업 트리 root의 레인 이름. 메인 작업 트리면 null (worktree인데 lane.json이 없으면 폴더 이름) */
export function laneOf(root = ROOT) {
  if (!treeGitInfo(root)?.linked) return null;
  const name = readLane(root)?.name;
  return LANE_RE.test(name ?? '') ? name : laneSlug(basename(root));
}
/** 이 세션 작업 트리의 레인 (메인이면 null) */
export const MY_LANE = laneOf(ROOT);

/**
 * hook 입력의 cwd가 here와 **같은 저장소의 다른 작업 트리** 안이면 그 트리 루트, 아니면 null (hook 진입점 run.mjs, #372).
 * 다른 클론·저장소 밖 폴더로는 넘기지 않는다 (공용 .git이 같아야 한다)
 */
export function sessionTreeFor(cwd, here = ROOT) {
  const root = treeRootOf(cwd);
  if (!root || samePath(root, here)) return null;
  const a = treeGitInfo(root);
  const b = treeGitInfo(here);
  return a && b && samePath(a.commonDir, b.commonDir) ? root : null;
}
export const WORKLOG_FILE = join(ROOT, 'docs', '작업로그.md');
/** 지난 주 작업로그 보관 폴더 (HP-5, scripts/archive-worklog.mjs). 파일은 작업로그-<주 id>.md */
export const WORKLOG_ARCHIVE_DIR = join(ROOT, 'docs', '기록');

/** 주차 (docs/기획서.md 마일스톤 표). 작업로그 보관 단위다. 버퍼는 끝이 없다 */
export const WORKLOG_WEEKS = [
  { id: 'W1', start: '2026-11-17', label: '11/17~11/23' },
  { id: 'W2', start: '2026-11-24', label: '11/24~11/30' },
  { id: 'W3', start: '2026-12-01', label: '12/01~12/07' },
  { id: 'W4', start: '2026-12-08', label: '12/08~12/14' },
  { id: 'W5', start: '2026-12-15', label: '12/15~12/20' },
  { id: '버퍼', start: '2026-12-21', label: '12/21~12/24' },
];
export const worklogArchiveName = (weekId) => `작업로그-${weekId}.md`;

/**
 * 작업로그 + 가장 최근 보관 파일 (HP-5 AC5). 주가 바뀐 직후에는 내 마지막 항목이 보관 파일에만 있을 수 있다.
 * 항목을 고르는 쪽(lastWorklogEntryOf)이 시각으로 판정하므로 이어 붙이는 순서는 상관없다. 항목 추가는 WORKLOG_FILE 끝에 한다.
 */
export function readWorklog({ file = WORKLOG_FILE, archiveDir = WORKLOG_ARCHIVE_DIR } = {}) {
  const latest = [...WORKLOG_WEEKS].reverse().map((w) => readText(join(archiveDir, worklogArchiveName(w.id)))).find((t) => t !== null);
  return [latest, readText(file)].filter((t) => t !== null).join('\n\n');
}

// 두 사람이 영역별로 병렬 개발한다 (11-19 결정). 현재 작업 스냅샷은 사람별 파일 docs/handoff/NOW-<key>.md이고,
// key는 PC id 접두다 (dh-ssafy → dh). 같은 사람의 PC 사이에서는 이 파일로 교대한다.
export const OWNER_KEYS = ['dh', 'js'];

/** PC id → 사람 key (dh/js). 모르면 null */
export function ownerKey(pcId) {
  const k = String(pcId || '').split('-')[0];
  return OWNER_KEYS.includes(k) ? k : null;
}

/** 사람 key의 NOW 파일 경로. lane이 있으면 그 레인 세션 것 (NOW-dh.wp-4.md, #372) */
// lane은 문자열일 때만 쓴다: OWNER_KEYS.map(nowRelPath)처럼 배열 번호가 들어와도 메인 NOW를 가리키게
export const nowRelPath = (key, lane = null) => `docs/handoff/NOW-${key}${typeof lane === 'string' && lane ? `.${lane}` : ''}.md`;
export const nowFileOf = (key, lane = null) => join(ROOT, nowRelPath(key, lane));
/** NOW 파일 경로 → { key, lane } (메인 NOW면 lane null). NOW 파일이 아니면 null */
export function parseNowPath(rel) {
  const m = /^docs\/handoff\/NOW-([a-z]+)(?:\.([a-z0-9][a-z0-9-]{0,23}))?\.md$/.exec(String(rel ?? '').replace(/\\/g, '/'));
  return m && OWNER_KEYS.includes(m[1]) ? { key: m[1], lane: m[2] ?? null } : null;
}
export const otherOwnerKey = (key) => OWNER_KEYS.find((k) => k !== key) ?? null;

/** 이 PC에 등록된 PC id (.harness/pc.json). 등록부 검증은 env-check.currentPc가 한다 */
export function localPcId() {
  // worktree(레인)에는 보통 pc.json이 없으므로 메인 작업 트리의 등록을 쓴다 (#372)
  for (const dir of [SHARED_HARNESS_DIR, join(ROOT, '.harness')]) {
    try {
      const id = JSON.parse(readFileSync(join(dir, 'pc.json'), 'utf8')).id;
      if (id) return id;
    } catch {
      // 다음 위치
    }
  }
  return null;
}

/** 이 세션의 NOW 파일 (저장소 기준 경로). 레인 세션이면 그 레인 것. PC 미등록이면 null */
export function myNowRel() {
  const key = ownerKey(localPcId());
  return key ? nowRelPath(key, MY_LANE) : null;
}
/** 이 세션의 NOW 파일 절대 경로. PC 미등록이면 null */
export function myNowFile() {
  const rel = myNowRel();
  return rel ? join(ROOT, rel) : null;
}
export const PROTECTED_BRANCHES = ['main', 'develop'];
export const isWin = process.platform === 'win32';

/** hook 안의 fetch가 인증 창(Windows Git Credential Manager)이나 터미널 프롬프트로 멈추지 않게 하는 env */
export const NON_INTERACTIVE_GIT_ENV = { GIT_TERMINAL_PROMPT: '0', GCM_INTERACTIVE: 'never' };

/** git 실행. 한글 경로가 escape되지 않도록 core.quotepath=false. env는 process.env에 덧붙인다 */
export function git(args, { cwd = ROOT, timeout, env } = {}) {
  const r = spawnSync('git', ['-c', 'core.quotepath=false', ...args], {
    cwd,
    encoding: 'utf8',
    timeout,
    windowsHide: true,
    env: env ? { ...process.env, ...env } : undefined,
  });
  return { ok: r.status === 0, out: (r.stdout || '').trim(), err: (r.stderr || '').trim(), status: r.status };
}

export function isGitRepo(cwd = ROOT) {
  return git(['rev-parse', '--is-inside-work-tree'], { cwd }).ok;
}

/** 현재 브랜치 이름. 커밋이 없는 브랜치에서도 동작. detached면 null */
export function currentBranch(cwd = ROOT) {
  const r = git(['symbolic-ref', '--short', '-q', 'HEAD'], { cwd });
  return r.ok ? r.out : null;
}

export function hasCommits(cwd = ROOT) {
  return git(['rev-parse', '--verify', '-q', 'HEAD'], { cwd }).ok;
}

export function isMerging(cwd = ROOT) {
  const r = git(['rev-parse', '--git-path', 'MERGE_HEAD'], { cwd });
  return r.ok && existsSync(resolve(cwd, r.out));
}

/** 기능 ID 추출: feature/F-05-analysis → F-05, feature/F-05a-analysis-zip → F-05a */
export function featureIdFrom(text) {
  const m = /F-\d{2}(?:[a-z](?![a-z]))?/.exec(text || '');
  return m ? m[0] : null;
}

let stdinRaw;
/** stdin 원문. 한 번만 읽고 기억한다 (hook 진입점 run.mjs가 먼저 읽고 같은 프로세스의 hook이 다시 읽는다, #372) */
export function readStdinRaw() {
  if (stdinRaw === undefined) {
    try {
      stdinRaw = readFileSync(0, 'utf8');
    } catch {
      stdinRaw = '';
    }
  }
  return stdinRaw;
}

/** stdin 전체를 JSON으로 읽는다 (Claude Code hook 입력) */
export function readStdinJson() {
  try {
    const raw = readStdinRaw();
    return raw.trim() ? JSON.parse(raw) : {};
  } catch {
    return {};
  }
}

export function readText(path) {
  try {
    return readFileSync(path, 'utf8');
  } catch {
    return null;
  }
}

/** 마크다운에서 `## 제목` 섹션 본문을 뽑는다 */
export function mdSection(md, title) {
  if (!md) return '';
  const lines = md.split(/\r?\n/);
  const start = lines.findIndex((l) => l.replace(/^##\s+/, '').trim().startsWith(title) && l.startsWith('## '));
  if (start < 0) return '';
  const out = [];
  for (let i = start + 1; i < lines.length; i++) {
    if (lines[i].startsWith('## ')) break;
    out.push(lines[i]);
  }
  return out.join('\n').trim();
}

// 체크포인트 대상: 실제 작업 산출물 (하네스 자체, 기획서는 제외)
const WORK_WATCH = /^(backend\/|frontend\/|docs\/specs\/)/;
const WORK_IGNORE = /(^|\/)(node_modules|build|dist|\.gradle)\/|(^|\/)CLAUDE\.md$/;
/** 체크포인트 대상 작업 파일인가 (저장소 기준 경로) */
export const isWorkFile = (p) => WORK_WATCH.test(p) && !WORK_IGNORE.test(p);

/** 미커밋 작업 파일과 mtime [{ path, mtime }] (지운 파일 제외). timeout: git status 제한 시간 */
export function dirtyWorkFiles(cwd = ROOT, { timeout } = {}) {
  const st = git(['status', '--porcelain', '-z', '--untracked-files=all'], { cwd, timeout });
  if (!st.ok || !st.out) return [];
  // -z 형식: "XY path\0" (rename/copy는 뒤에 원래 경로가 하나 더 붙음)
  const tokens = st.out.split('\0').filter(Boolean);
  const out = [];
  for (let i = 0; i < tokens.length; i++) {
    const t = tokens[i];
    const p = t.slice(3);
    if (/[RC]/.test(t.slice(0, 2))) i++;
    if (!isWorkFile(p)) continue;
    try {
      out.push({ path: p, mtime: statSync(join(cwd, p)).mtimeMs });
    } catch {
      // 삭제된 파일
    }
  }
  return out;
}

/** 파일 mtime(ms). 없으면 null */
export function mtimeOf(path) {
  try {
    return statSync(path).mtimeMs;
  } catch {
    return null;
  }
}

/** 내 NOW 파일보다 1초 넘게 나중에 바뀐 미커밋 작업 파일 경로. 최근 것부터. PC 미등록(nowFile null)이면 판정하지 않는다. timeout: git status 제한 시간 (세션 시작 예산) */
export function workFilesNewerThanNow(cwd = ROOT, nowFile = myNowFile(), { timeout } = {}) {
  if (!nowFile) return [];
  const nowMtime = mtimeOf(nowFile) ?? 0;
  return dirtyWorkFiles(cwd, { timeout })
    .filter((f) => f.mtime > nowMtime + 1000)
    .sort((a, b) => b.mtime - a.mtime)
    .map((f) => f.path);
}

/** 로컬 시간 YYYY-MM-DD HH:mm */
export function nowStamp(d = new Date()) {
  const p = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`;
}

/** 작업로그 헤더·NOW "갱신:" 줄에 쓰는 기록 머리 "YYYY-MM-DD HH:mm · 작업자 · PC id · 브랜치" (AI가 시각을 짐작해 쓰지 않게) */
export function recordStamp({ date = new Date(), author, pcId, branch }) {
  return `${nowStamp(date)} · ${author || '?'} · ${pcId || 'unknown-pc'} · ${branch || '(detached)'}`;
}

/** 작업로그 항목 [{ at: 'YYYY-MM-DD HH:mm', author, pcId, text }] (문서 순서). 헤더 "## 날짜 [시각] · 작업자 · PC id · 브랜치" */
export function worklogEntries(log) {
  if (!log) return [];
  return log
    .split(/\r?\n(?=## )/)
    .filter((e) => e.startsWith('## '))
    .map((text) => {
      const m = /^## (\d{4}-\d{2}-\d{2})(?: (\d{2}:\d{2}))? · ([^·\n]+?) · ([\w-]+) · /.exec(text);
      return m ? { at: `${m[1]} ${m[2] || '00:00'}`, author: m[3], pcId: m[4], text } : { at: null, author: null, pcId: null, text };
    });
}

/**
 * 이 사람(key)의 가장 최근 작업로그 항목. 병렬 작업이라 상대 항목은 건너뛴다.
 * unknown-pc 항목(미등록 PC의 handoff.mjs)은 작업자가 이 사람 PC의 github 계정일 때만 넣는다 (pcs: pcs.json의 pcs).
 * union 머지 뒤에는 문서 순서가 시간순이 아닐 수 있어 시각으로 고른다 (같으면 뒤의 것).
 */
export function lastWorklogEntryOf(entries, key, pcs = {}) {
  const accounts = new Set(
    Object.entries(pcs)
      .filter(([id, p]) => ownerKey(id) === key && p?.github)
      .map(([, p]) => p.github),
  );
  const mine = entries.filter((e) => e.pcId && (ownerKey(e.pcId) === key || (e.pcId === 'unknown-pc' && accounts.has(e.author))));
  return mine.reduce((best, e) => (!best || e.at >= best.at ? e : best), null);
}

/**
 * 직전 작업 PC: 내 NOW "갱신:" 줄과 내 마지막 작업로그 항목 중 더 최근 것.
 * (자동 handoff.mjs는 NOW의 갱신 줄만 바꾸고 본문은 그대로 둔다)
 * knownIds: pcs.json의 id 목록. 모르는 id와 다른 사람의 PC는 무시한다
 * (상대가 내 NOW 파일을 처음 만들어 준 경우처럼, 다른 사람 PC에서 쓴 기록은 내 PC 전환이 아니다)
 */
export function previousPc({ nowText, entry, knownIds, key }) {
  const nowHead = /^갱신: (\d{4}-\d{2}-\d{2})(?: (\d{2}:\d{2}))?.*?\bPC: ([\w-]+)/m.exec(nowText || '');
  const cands = [];
  if (nowHead) cands.push({ at: `${nowHead[1]} ${nowHead[2] || '00:00'}`, id: nowHead[3] });
  if (entry?.pcId) cands.push({ at: entry.at, id: entry.pcId });
  return (
    cands
      .filter((c) => c.id === 'unknown-pc' || (knownIds.includes(c.id) && (!key || ownerKey(c.id) === key)))
      .sort((a, b) => (a.at < b.at ? 1 : -1))[0]?.id ?? null
  );
}

/** assistant 메시지 한 줄의 usage를 { ctx, input, cacheWrite, cacheRead, output, model, at }로. at = 턴 시각(ms, 모르면 null, #140). usage가 없으면 null */
function usageOf(line) {
  let o;
  try {
    o = JSON.parse(line);
  } catch {
    return null;
  }
  const u = o.type === 'assistant' ? o.message?.usage : null;
  if (!u) return null;
  const input = u.input_tokens || 0;
  const cacheWrite = u.cache_creation_input_tokens || 0;
  const cacheRead = u.cache_read_input_tokens || 0;
  return {
    id: o.message.id,
    model: o.message.model || '',
    input,
    cacheWrite,
    cacheRead,
    output: u.output_tokens || 0,
    ctx: input + cacheWrite + cacheRead,
    at: Number.isFinite(Date.parse(o.timestamp ?? '')) ? Date.parse(o.timestamp) : null,
  };
}

/** Claude Code transcript(JSONL)의 턴별 usage. 스트리밍으로 같은 message.id가 여러 줄 남으므로 마지막 줄만 쓴다 */
export function transcriptUsage(path) {
  const byId = new Map();
  const text = readText(path) || '';
  for (const line of text.split('\n')) {
    const u = line && usageOf(line);
    if (u) byId.set(u.id, u);
  }
  return [...byId.values()];
}

/**
 * 입력 환산치: 캐시 쓰기 1.25배, 캐시 읽기 0.1배, 출력 5배 (모델 간 단가 차이는 무시한 대략치).
 * token-report(usageSummary, 세션별)와 weekly(dayBuckets, 날짜별)가 함께 쓴다
 */
export const weightedTokens = (u) => u.input + u.cacheWrite * 1.25 + u.cacheRead * 0.1 + u.output * 5;

/** 턴 usage 합계 (weighted = weightedTokens) */
export function usageSummary(turns) {
  const s = { turns: turns.length, input: 0, cacheWrite: 0, cacheRead: 0, output: 0, maxCtx: 0, models: new Set() };
  for (const t of turns) {
    s.input += t.input;
    s.cacheWrite += t.cacheWrite;
    s.cacheRead += t.cacheRead;
    s.output += t.output;
    s.maxCtx = Math.max(s.maxCtx, t.ctx);
    if (t.model) s.models.add(t.model.replace(/^claude-/, ''));
  }
  s.avgCtx = s.turns ? (s.input + s.cacheWrite + s.cacheRead) / s.turns : 0;
  s.weighted = weightedTokens(s);
  return s;
}

/** 마지막 턴의 컨텍스트 크기(토큰). 큰 transcript도 빠르게 읽도록 끝부분만 본다. 모르면 0 */
export function lastContextTokens(path, tailBytes = 512 * 1024) {
  try {
    const fd = openSync(path, 'r');
    try {
      const size = fstatSync(fd).size;
      const len = Math.min(size, tailBytes);
      const buf = Buffer.alloc(len);
      readSync(fd, buf, 0, len, size - len);
      const lines = buf.toString('utf8').split('\n');
      for (let i = lines.length - 1; i >= 0; i--) {
        const u = usageOf(lines[i]);
        if (u) return u.ctx;
      }
    } finally {
      closeSync(fd);
    }
  } catch {
    // transcript 없음
  }
  return 0;
}

/**
 * SessionStart 화면 배너 (systemMessage). additionalContext는 모델에만 가므로 사람에게는 이것만 보인다.
 * 누구·어느 PC·브랜치·환경·주의·follow-up 이슈·내/상대 현재 기능을 몇 줄로 요약한다.
 */
export function sessionBanner({ pc, branch, envBad = [], receivedLines = [], warnings = [], syncLines = [], issueLine, roadmapLines = [], laneLines = [], myFeature, peerName, peerFeature }) {
  const cut = (t, n = 90) => (t.length > n ? `${t.slice(0, n - 1)}…` : t);
  let who = `👤 ? · 🖥️ 미등록 PC (hostname ${pc?.hostname ?? '?'}) → node scripts/setup.mjs --pc <id>`;
  if (pc?.id) {
    // label은 "김동환 SSAFY 교육장"처럼 사람 이름으로 시작한다
    const label = String(pc.label ?? '');
    const place = pc.owner && label.startsWith(pc.owner) ? label.slice(pc.owner.length).trim() : label;
    who = `👤 ${pc.owner ?? '?'} · 🖥️ ${place || pc.id} (${pc.id})`;
  }
  const lines = [`[바이브노트] ${who} · 🌿 ${branch ?? '?'}`];
  lines.push(envBad.length ? `환경: ${envBad.join(', ')}` : '환경 ✅');
  // 나에게 넘어온 것 (#314, roadmap.mjs receivedLines): 받는 쪽이 놓치지 않게 경고보다 먼저 보인다
  for (const r of receivedLines) lines.push(cut(r, 150));
  // 경고는 대개 "상태. 할 일." 순서라 첫 문장만 자르면 할 일이 빠진다 → 길이로만 자른다
  for (const w of warnings) lines.push(`⚠️ ${cut(w, 110)}`);
  // 자동 동기화 결과 (scripts/lib/sync.mjs): 줄마다 ✅·⚠️·⏸️로 시작한다
  for (const s of syncLines) lines.push(`🔄 ${cut(s.replace(/^- /, ''), 110)}`);
  if (issueLine) lines.push(issueLine);
  // 로드맵 (scripts/lib/roadmap.mjs bannerLines): 🗺️ 트랙별 다음 항목, 🤝·⚠️·📅 넘겨주는 시점
  for (const r of roadmapLines) lines.push(cut(r, 150));
  // 동시 세션 (#372, scripts/lib/lanes.mjs sessionsBlock): 🧵 이 세션 레인·작업 트리 수, 띄울 만한 레인 후보
  for (const l of laneLines) lines.push(cut(l, 150));
  if (myFeature) lines.push(`내 작업: ${cut(myFeature)}`);
  if (peerFeature) lines.push(`${peerName ?? '상대'}: ${cut(peerFeature)}`);
  return lines.join('\n');
}
