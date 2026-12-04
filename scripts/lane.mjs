#!/usr/bin/env node
// 동시 세션 레인 (#372, 기획서 7.8절 18). 같은 사람이 worktree 여러 개에서 Claude 세션을 동시에 돌린다.
// 레인 = .claude/worktrees/<레인> worktree 하나 + 자기 브랜치 + 자기 NOW 파일(NOW-<key>.<레인>.md) + 자기 dev 서버 포트(.harness/lane.json).
//
// 사용법:
//   node scripts/lane.mjs [list]              이 PC의 세션(메인·레인)과 브랜치·포트·NOW 요약, 상한
//   node scripts/lane.mjs suggest             지금 동시 레인으로 띄울 만한 내 로드맵 항목 (사람 승인 뒤 new)
//   node scripts/lane.mjs new <ID> [--slug s] [--branch b] [--name 레인] [--open]
//                                             레인 만들기: worktree·브랜치(있으면 이어 감)·node_modules 연결·포트·레인 NOW.
//                                             --open이면 새 터미널에서 그 폴더의 claude 세션을 띄운다
//   node scripts/lane.mjs open <레인>          그 레인 폴더에서 새 claude 세션(터미널)을 띄운다
//   node scripts/lane.mjs init                지금 worktree를 레인으로 등록 (git worktree add로 직접 만든 것: 포트·node_modules·NOW)
//   node scripts/lane.mjs ports [--json]      지금 작업 트리의 dev 서버 포트 (vite·bootRun·ui-check가 같은 값을 읽는다)
//   node scripts/lane.mjs done <레인> [--abandon]
//                                             레인 정리: 미커밋 변경·push 안 한 커밋이 없어야 한다. 브랜치가 develop에 머지되지 않았으면 --abandon
//   node scripts/lane.mjs prune               develop에 머지되어 끝난 내 레인 NOW 파일을 지금 브랜치에서 git rm (다음 커밋에 들어간다)
//
// 레인을 만들고(new·open·init·done·prune) 바꾸는 명령은 permissions.allow에 넣지 않는다: 실행할 때마다 사람이 승인한다.
import { spawn, spawnSync } from 'node:child_process';
import { existsSync, lstatSync, mkdirSync, rmdirSync, symlinkSync, unlinkSync, writeFileSync } from 'node:fs';
import { userInfo } from 'node:os';
import { join, relative } from 'node:path';
import {
  LANE_RE,
  MAIN_ROOT,
  MY_LANE,
  NON_INTERACTIVE_GIT_ENV,
  PROTECTED_BRANCHES,
  ROOT,
  currentBranch,
  git,
  isWin,
  laneFileOf,
  localPcId,
  mdSection,
  nowRelPath,
  nowStamp,
  ownerKey,
  parseNowPath,
  readLane,
  readText,
  samePath,
  treeGitInfo,
} from './lib/common.mjs';
import { loadPcs } from './lib/env-check.mjs';
import { LANES_DIR_REL, LANE_DB_GRANT, MAX_SESSIONS, branchMergedInto, laneCandidates, laneDbName, laneNameFor, lanePorts, listTrees, nextSlot, portsOf } from './lib/lanes.mjs';
import { nowHeadline } from './lib/peer.mjs';
import { laneNowHeader } from './lib/records.mjs';
import { ROADMAP_FILE, branchMatches, fetchRoadmapPrs, loadView, normalizeItemId } from './lib/roadmap.mjs';

const args = process.argv.slice(2);
const cmd = args[0] && !args[0].startsWith('--') ? args[0] : 'list';
const opt = (name) => {
  const i = args.indexOf(name);
  return i >= 0 ? (args[i + 1] ?? '') : null;
};
const has = (name) => args.includes(name);
const die = (msg, code = 1) => {
  console.error(`❌ ${msg}`);
  process.exit(code);
};

const pcId = localPcId();
const key = ownerKey(pcId);
const owner = loadPcs()[pcId]?.owner;
const rel = (p) => relative(MAIN_ROOT, p).replace(/\\/g, '/') || '.';
const g = (a, o = {}) => git(a, { cwd: ROOT, env: NON_INTERACTIVE_GIT_ENV, ...o });

/** 레인 NOW 처음 내용 (머리말 + 갱신 줄 + 본문) */
function laneNowText({ lane, branch, id, ports, task, mainBranch }) {
  const author = g(['config', 'user.name']).out || userInfo().username;
  const cutTask = task.length > 80 ? `${task.slice(0, 79)}…` : task;
  return [
    laneNowHeader({ owner, lane, mainRel: nowRelPath(key) }),
    `갱신: ${nowStamp()} · 작업자: ${author} · PC: ${pcId} · 브랜치: ${branch}`,
    '',
    '## 현재 기능',
    '',
    `**${id ?? lane}** · 브랜치 \`${branch}\` · 레인 \`${lane}\` (BE :${ports.be} · FE :${ports.fe})${cutTask ? ` · ${cutTask}` : ''}`,
    '',
    '## 진행',
    '- 레인을 만들었다 (`node scripts/lane.mjs new`). 아직 시작 전',
    '',
    '## 바로 다음 할 일',
    `1. 이 레인 세션에서 \`/pickup\` → spec이 없으면 \`/spec ${id ?? '<ID>'}\`, APPROVED면 \`/implement ${id ?? '<ID>'}\``,
    '',
    '## 막힌 점 / 결정 필요',
    '- 없음',
    '',
    '## 주의',
    `- 동시 세션: 메인 작업 트리(\`${mainBranch ?? '?'}\`)와 다른 레인이 같은 파일을 고치지 않게 한다. 메인 작업 트리에서 \`git switch\` 하지 않는다`,
    '',
  ].join('\n');
}

/** FE 의존성을 메인 작업 트리의 것으로 잇는다 (worktree마다 npm install하지 않는다. OneDrive 동기화 부담도 줄인다) */
function linkNodeModules(root) {
  const target = join(MAIN_ROOT, 'frontend', 'node_modules');
  const link = join(root, 'frontend', 'node_modules');
  if (samePath(root, MAIN_ROOT) || !existsSync(target)) return '⚠️ 메인 작업 트리에 frontend/node_modules가 없어 연결하지 않음 (메인에서 npm install 뒤 lane.mjs init)';
  if (existsSync(link)) return 'frontend/node_modules 있음';
  symlinkSync(target, link, isWin ? 'junction' : 'dir');
  return `frontend/node_modules → 메인 작업 트리 (${isWin ? 'junction' : 'symlink'})`;
}

/** 링크만 지운다 (대상 폴더는 그대로). git worktree remove가 링크를 따라 메인의 node_modules를 지우지 않게 먼저 뗀다 */
function unlinkNodeModules(root) {
  const link = join(root, 'frontend', 'node_modules');
  let st;
  try {
    st = lstatSync(link);
  } catch {
    return;
  }
  if (!st.isSymbolicLink()) die(`${rel(link)}가 링크가 아닌 실제 폴더입니다. 지우기 전에 확인하세요 (레인에서 npm install을 했을 수 있음)`);
  try {
    unlinkSync(link);
  } catch {
    rmdirSync(link); // Windows junction
  }
}

/** 레인 로컬 DB 안내 (PC마다 한 번 권한이 필요하다) */
const dbNote = (db) => `- 로컬 DB: ${db} (bootRun이 처음 띄울 때 만든다. PC마다 한 번 MySQL root로: ${LANE_DB_GRANT})`;

/** 지금 작업 트리(또는 root)를 레인으로 등록: lane.json·node_modules·NOW */
function register(root, { name, branch, id = null, task = '' }) {
  const trees = listTrees();
  const existing = readLane(root);
  const slot = existing?.slot ?? nextSlot(trees);
  const ports = existing?.ports ?? portsOf(slot);
  // 레인마다 로컬 DB를 나눈다 (bootRun이 읽는다, #372 reviewer)
  const db = existing?.db ?? laneDbName(name);
  mkdirSync(join(root, '.harness'), { recursive: true });
  writeFileSync(laneFileOf(root), `${JSON.stringify({ name, slot, ports, db, branch, roadmapId: id, createdAt: existing?.createdAt ?? new Date().toISOString() }, null, 2)}\n`);
  const linked = linkNodeModules(root);
  const nowRel = nowRelPath(key, name);
  const nowFile = join(root, nowRel);
  let nowNote = `${nowRel} 있음`;
  if (!existsSync(nowFile)) {
    writeFileSync(nowFile, laneNowText({ lane: name, branch, id, ports, task, mainBranch: trees.find((t) => t.main)?.branch }), 'utf8');
    nowNote = `${nowRel} 만듦 (커밋은 그 레인 세션이 한다)`;
  }
  return { slot, ports, db, linked, nowNote };
}

/** 새 터미널에서 root의 claude 세션을 띄운다 (첫 입력 /pickup) */
function openSession(root) {
  const prompt = '/pickup';
  let child;
  if (isWin) {
    // Windows Terminal이 있으면 새 창, 없으면 cmd 창
    const hasWt = spawnSync('where', ['wt'], { stdio: 'ignore', windowsHide: true }).status === 0;
    child = hasWt
      ? spawn('wt', ['-w', 'new', '-d', root, 'cmd', '/k', 'claude', prompt], { detached: true, stdio: 'ignore', windowsHide: false })
      : spawn('cmd', ['/c', 'start', '""', '/D', root, 'cmd', '/k', 'claude', prompt], { detached: true, stdio: 'ignore', windowsHide: false, shell: false });
  } else if (process.platform === 'darwin') {
    // 경로의 공백이 셸에서 갈라지지 않게 작은따옴표로 감싼다 (AppleScript 문자열 안이라 \·"는 JSON 이스케이프로, #372 reviewer)
    const script = `tell application "Terminal" to do script "cd '${JSON.stringify(root).slice(1, -1)}' && claude ${prompt}"`;
    child = spawn('osascript', ['-e', script], { detached: true, stdio: 'ignore' });
  } else {
    console.log(`새 터미널에서: cd "${root}" && claude ${prompt}`);
    return false;
  }
  child.on('error', (e) => console.error(`⚠️ 터미널을 띄우지 못함: ${e.message} → 새 터미널에서 cd "${root}" && claude ${prompt}`));
  child.unref();
  return true;
}
function treeByLane(name) {
  return listTrees().find((t) => t.lane === name) ?? null;
}

function headline(root, lane) {
  const text = key ? readText(join(root, nowRelPath(key, lane))) : null;
  return text ? nowHeadline(text).feature : '(NOW 없음)';
}

// ── 명령 ──
if (!key && cmd !== 'ports') die('PC가 등록되지 않았습니다: node scripts/setup.mjs --pc <id>');

if (cmd === 'list') {
  const trees = listTrees();
  console.log(`동시 세션 ${trees.length}/${MAX_SESSIONS} (메인 포함, 기획서 7.8절 18)${trees.length > MAX_SESSIONS ? ' ⚠️ 상한 초과' : ''}`);
  for (const t of trees) {
    const here = samePath(t.root, ROOT) ? ' ← 이 세션' : '';
    const ports = t.ports ? `BE :${t.ports.be} · FE :${t.ports.fe}` : '포트 미등록 → 그 폴더에서 node scripts/lane.mjs init';
    console.log(`- ${t.main ? '메인' : `레인 ${t.lane}`} · ${t.branch ?? '(detached)'} · ${ports} · ${rel(t.root)}${here}`);
    console.log(`  ${headline(t.root, t.lane)}`);
  }
} else if (cmd === 'ports') {
  const p = lanePorts(ROOT);
  console.log(has('--json') ? JSON.stringify(p) : `BE :${p.be} · FE :${p.fe}${MY_LANE ? ` (레인 ${MY_LANE})` : ''}`);
} else if (cmd === 'suggest') {
  const trees = listTrees();
  const md = readText(ROADMAP_FILE);
  if (!md) die('docs/로드맵.md를 읽지 못함');
  const prsRes = await fetchRoadmapPrs({ timeout: 15000 });
  const { view } = loadView(md, prsRes, { branches: [...trees.map((t) => t.branch).filter(Boolean)] });
  const list = laneCandidates(view, key, { trees, branchMatches });
  console.log(`동시 세션 ${trees.length}/${MAX_SESSIONS}${prsRes.ok ? '' : ' (PR 상태 조회 실패: 의존·진행 판정이 부정확할 수 있음)'}`);
  if (trees.length >= MAX_SESSIONS) console.log(`⏸️ 상한에 닿았습니다. 레인을 끝내거나(lane.mjs done) 상한을 바꾸는 결정(12/08 중간 점검) 뒤에 띄웁니다.`);
  if (!list.length) console.log('지금 띄울 만한 항목 없음 (내 미완료 항목 중 의존이 끝났고 2일 안에 시작하는 것)');
  for (const c of list) {
    console.log(`- ${c.id} [${c.track}] ${c.start ?? '?'}~${c.end ?? '?'} · ${c.model || '모델 ?'}${c.resume ? ' · 🔁 이어 가기(브랜치 있음)' : ''}`);
    console.log(`  ${c.task.length > 110 ? `${c.task.slice(0, 109)}…` : c.task}`);
  }
  if (list.length && trees.length < MAX_SESSIONS) console.log(`\n사람이 고르면: node scripts/lane.mjs new <ID> --open (파일이 겹치는 항목은 함께 띄우지 않는다)`);
} else if (cmd === 'new') {
  const raw = args[1];
  const id = normalizeItemId(raw);
  const name = opt('--name') || laneNameFor(id ?? raw);
  if (!LANE_RE.test(name ?? '')) die(`레인 이름 "${name}"이 형식(소문자·숫자·하이픈 24자)이 아닙니다 → --name`);
  const trees = listTrees();
  if (trees.length >= MAX_SESSIONS) die(`동시 세션이 이미 ${trees.length}/${MAX_SESSIONS}입니다. 끝난 레인을 lane.mjs done으로 정리하거나 상한 결정(lanes.mjs MAX_SESSIONS) 뒤에 만듭니다`);
  if (trees.some((t) => t.lane === name)) die(`레인 ${name}이 이미 있습니다 (lane.mjs list)`);
  const path = join(MAIN_ROOT, LANES_DIR_REL, name);
  if (existsSync(path)) die(`${rel(path)} 폴더가 이미 있습니다`);

  g(['fetch', '--quiet', 'origin'], { timeout: 30000 });
  // 브랜치: --branch > 이 항목의 기존 브랜치(로컬·원격) > 새 feature/<ID>-<slug>
  let branch = opt('--branch');
  if (!branch && id) {
    const refs = g(['for-each-ref', '--format=%(refname:short)', 'refs/heads', 'refs/remotes/origin']).out.split('\n').filter(Boolean);
    const found = [...new Set(refs.map((r) => r.replace(/^origin\//, '')).filter((b) => b !== 'HEAD' && !PROTECTED_BRANCHES.includes(b) && branchMatches(b, id)))];
    if (found.length > 1) die(`${id} 브랜치가 여럿입니다: ${found.join(', ')} → --branch로 고르세요`);
    branch = found[0] ?? null;
  }
  const isNew = !branch;
  if (isNew) {
    if (!id) die('항목 ID가 아니면 --branch feature/<이름>을 주세요');
    const spec = g(['ls-tree', '--name-only', 'origin/develop', 'docs/specs/']).out.split('\n').map((f) => f.split('/').pop()).find((f) => f.toLowerCase().startsWith(`${id.toLowerCase()}-`));
    const slug = opt('--slug') || spec?.slice(id.length + 1).replace(/\.md$/, '');
    if (!slug) die(`새 브랜치 이름이 필요합니다: --slug <영문-slug> (feature/${id}-<slug>)`);
    branch = `feature/${id}-${slug}`;
  }
  if (PROTECTED_BRANCHES.includes(branch)) die('보호 브랜치로 레인을 만들 수 없습니다');
  const local = g(['rev-parse', '--verify', '-q', `refs/heads/${branch}`]).ok;
  const remote = g(['rev-parse', '--verify', '-q', `refs/remotes/origin/${branch}`]).ok;
  const add = local
    ? ['worktree', 'add', path, branch]
    : remote
      ? ['worktree', 'add', '-b', branch, path, `origin/${branch}`]
      : ['worktree', 'add', '-b', branch, path, 'origin/develop'];
  const r = g(add, { timeout: 120000 });
  if (!r.ok) die(`git ${add.join(' ')} 실패:\n${r.err}`);
  // origin/develop에서 새로 만든 브랜치가 develop을 upstream으로 잡지 않게 한다 (첫 push는 git push -u origin <브랜치>)
  if (isNew) g(['branch', '--unset-upstream', branch]);

  const task = id ? (loadView(readText(ROADMAP_FILE) || '', null, { branches: [] }).view.byId.get(id)?.task ?? '') : '';
  const info = register(path, { name, branch, id, task });
  console.log(`✅ 레인 ${name} · ${branch}${isNew ? ' (새 브랜치, develop 기준)' : local ? ' (로컬 브랜치 이어 감)' : ' (원격 브랜치 이어 감)'}`);
  console.log(`- 폴더: ${rel(path)}`);
  console.log(`- 포트: BE :${info.ports.be} · FE :${info.ports.fe} (bootRun·vite·ui-check가 .harness/lane.json을 읽는다)`);
  console.log(dbNote(info.db));
  console.log(`- ${info.linked}`);
  console.log(`- ${info.nowNote}`);
  const opened = has('--open') && openSession(path);
  console.log(
    opened
      ? '- 새 터미널에서 claude 세션을 띄웠습니다 (첫 입력 /pickup). 모델·effort는 그 세션에서 고릅니다 (CLAUDE.md "세션 운영")'
      : `- 세션 시작: 새 터미널에서 cd "${path}" 후 claude (또는 lane.mjs open ${name}). 지금 세션을 옮기려면 EnterWorktree(path)`,
  );
} else if (cmd === 'open') {
  const t = treeByLane(args[1]);
  if (!t) die(`레인 ${args[1] ?? '?'}이 없습니다 (lane.mjs list)`);
  if (openSession(t.root)) console.log(`✅ ${rel(t.root)}에서 새 claude 세션을 띄웠습니다`);
} else if (cmd === 'init') {
  const info = treeGitInfo(ROOT);
  if (!info?.linked || !MY_LANE) die('메인 작업 트리입니다. 레인 등록은 worktree 안에서 합니다');
  const branch = currentBranch();
  const r = register(ROOT, { name: MY_LANE, branch, id: normalizeItemId(branch?.split('/')[1]?.split('-').slice(0, 2).join('-')) });
  console.log(`✅ 레인 ${MY_LANE} 등록 · BE :${r.ports.be} · FE :${r.ports.fe}\n${dbNote(r.db)}\n- ${r.linked}\n- ${r.nowNote}`);
} else if (cmd === 'done') {
  const name = args[1];
  const t = treeByLane(name);
  if (!t) die(`레인 ${name ?? '?'}이 없습니다 (lane.mjs list)`);
  if (samePath(t.root, ROOT)) die('지금 세션이 이 레인 안에 있습니다. 메인 작업 트리나 다른 레인의 세션에서 정리합니다');
  const at = (a) => git(a, { cwd: t.root, env: NON_INTERACTIVE_GIT_ENV });
  if (at(['status', '--porcelain']).out) die(`${rel(t.root)}에 커밋 안 한 변경이 있습니다. 그 레인 세션에서 커밋·push 하거나 /handoff 하세요`);
  g(['fetch', '--quiet', 'origin'], { timeout: 30000 });
  if (!t.branch) die(`${rel(t.root)}가 브랜치 위에 있지 않습니다 (detached). 그 레인에서 확인하세요`);
  // squash 머지도 머지로 본다 (조상·트리 비교·GitHub 머지 PR, #375 Codex)
  const merged = branchMergedInto(t.branch, 'origin/develop');
  // develop에 다 들어간 브랜치는 push 여부를 볼 필요가 없다. 아니면 원격에 모두 올라가 있어야 한다 (다른 PC에서 이어 갈 수 있게)
  if (!merged) {
    const hasRemote = g(['rev-parse', '--verify', '-q', `refs/remotes/origin/${t.branch}`]).ok;
    const ahead = hasRemote ? Number(g(['rev-list', '--count', `origin/${t.branch}..${t.branch}`]).out || 0) : null;
    if (ahead === null || ahead > 0) die(`${t.branch}에 push 안 한 커밋이 있습니다${ahead === null ? ' (원격 브랜치 없음)' : ` (${ahead}개)`}. 그 레인에서 git push 뒤 다시 합니다`);
  }
  if (!merged && !has('--abandon')) die(`${t.branch}가 develop에 머지되지 않았습니다. PR이 머지된 뒤 정리하거나, 그만두는 것이면 --abandon (브랜치·원격은 남는다)`);
  unlinkNodeModules(t.root);
  const r = g(['worktree', 'remove', t.root]);
  if (!r.ok) die(`git worktree remove 실패:\n${r.err}`);
  console.log(`✅ 레인 ${name} 정리 (${rel(t.root)}). 브랜치 ${t.branch}는 남겼다`);
  if (merged) console.log(`- 레인 NOW(${nowRelPath(key, name)})는 다음 브랜치에서 node scripts/lane.mjs prune으로 지운다`);
} else if (cmd === 'prune') {
  const branch = currentBranch();
  if (!branch || PROTECTED_BRANCHES.includes(branch)) die('보호 브랜치입니다. feature 브랜치에서 합니다');
  const active = new Set(listTrees().map((t) => t.lane).filter(Boolean));
  g(['fetch', '--quiet', 'origin'], { timeout: 30000 });
  const files = g(['ls-files', 'docs/handoff']).out.split('\n').filter(Boolean);
  const removed = [];
  for (const f of files) {
    const p = parseNowPath(f);
    if (!p?.lane || p.key !== key || active.has(p.lane)) continue;
    // 그 레인 NOW에 적힌 브랜치가 원격에 없거나 develop에 다 들어갔으면 끝난 레인이다 (같은 브랜치로 PR②를 이어 가면 develop 밖 커밋이 있다)
    // 갱신 줄의 브랜치 = 그 레인이 마지막으로 기록한 브랜치 (stamp가 쓴다)
    const b = /^갱신:.*브랜치: (\S+)/m.exec(readText(join(ROOT, f)) ?? '')?.[1];
    const remote = b && g(['rev-parse', '--verify', '-q', `refs/remotes/origin/${b}`]).ok;
    const finished = !remote || branchMergedInto(`origin/${b}`, 'origin/develop');
    if (!finished) {
      console.log(`- 남김 ${f}: ${b}에 develop 밖 커밋이 있다 (다른 PC에서 진행 중일 수 있음)`);
      continue;
    }
    const r = g(['rm', '-q', f]);
    if (r.ok) removed.push(f);
    else console.log(`⚠️ git rm ${f} 실패: ${r.err}`);
  }
  console.log(removed.length ? `✅ 지움 (다음 커밋에 들어간다):\n${removed.map((f) => `- ${f}`).join('\n')}` : '정리할 레인 NOW 없음');
} else {
  die(`알 수 없는 명령: ${cmd} (list·suggest·new·open·init·ports·done·prune)`, 2);
}
