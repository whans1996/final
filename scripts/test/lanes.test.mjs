// 동시 세션 레인 (#372): 작업 트리 목록·포트·레인 후보·세션 시작 블록·hook 넘기기 판정
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { test } from 'node:test';
import { laneOf, laneSlug, sessionTreeFor, treeGitInfo } from '../lib/common.mjs';
import { LANE_DB_GRANT, branchMergedInto, claudeProjectDirs, laneCandidates, laneDbName, laneNameFor, listTrees, nextSlot, portsOf, sessionsBlock } from '../lib/lanes.mjs';
import { parseRoadmap, roadmapStatus, roadmapView } from '../lib/roadmap.mjs';

// git hook(커밋 테스트 게이트) 안에서 돌면 GIT_DIR 등이 실제 저장소를 가리킨다. 임시 저장소 git이 실제 저장소를 건드리지 않게 지운다 (sync.test.mjs 상단)
for (const key of Object.keys(process.env)) if (key.startsWith('GIT_')) delete process.env[key];

const git = (cwd, ...args) => {
  const r = spawnSync('git', args, { cwd, encoding: 'utf8', windowsHide: true });
  assert.equal(r.status, 0, `git ${args.join(' ')}: ${r.stderr}`);
  return r.stdout.trim();
};

/** 임시 저장소 + worktree 하나 (.claude/worktrees/wp-4) */
function repoWithLane() {
  const dir = mkdtempSync(join(tmpdir(), 'lanes-'));
  const main = join(dir, 'repo');
  mkdirSync(main);
  git(main, 'init', '-q', '-b', 'develop');
  git(main, '-c', 'user.name=t', '-c', 'user.email=t@t', '-c', 'commit.gpgsign=false', 'commit', '-q', '--allow-empty', '-m', 'init');
  const lane = join(main, '.claude', 'worktrees', 'wp-4');
  git(main, 'worktree', 'add', '-q', '-b', 'feature/WP-4-x', lane);
  return { dir, main, lane };
}

test('작업 트리 목록: 메인이 맨 앞, 레인은 폴더 이름·브랜치·lane.json 포트', () => {
  const { dir, main, lane } = repoWithLane();
  try {
    let trees = listTrees(main);
    assert.equal(trees.length, 2);
    assert.deepEqual([trees[0].main, trees[0].branch, trees[0].slot], [true, 'develop', 0]);
    assert.deepEqual([trees[1].lane, trees[1].branch, trees[1].ports], ['wp-4', 'feature/WP-4-x', null]);
    // lane.json이 있으면 그 이름·포트
    mkdirSync(join(lane, '.harness'));
    writeFileSync(join(lane, '.harness', 'lane.json'), JSON.stringify({ name: 'wp-4', slot: 1, ports: portsOf(1) }));
    trees = listTrees(main);
    assert.deepEqual(trees[1].ports, { be: 8081, fe: 5174 });
    assert.equal(nextSlot(trees), 2);
    // 서브에이전트 격리 worktree(agent-*)는 세션이 아니다: 기본 목록·상한에서 빼고, 가드용 { agents: true }에만 넣는다
    git(main, 'worktree', 'add', '-q', '--detach', join(main, '.claude', 'worktrees', 'agent-a1b2c3'));
    assert.equal(listTrees(main).length, 2);
    assert.equal(listTrees(main, { agents: true }).length, 3);
    // worktree 판정·메인 찾기 (git을 띄우지 않고 .git 파일을 읽는다)
    const info = treeGitInfo(lane);
    assert.equal(info.linked, true);
    assert.equal(laneOf(lane), 'wp-4');
    assert.equal(laneOf(main), null);
    // hook 넘기기: 같은 저장소의 다른 작업 트리만, 하위 폴더도 그 트리로
    assert.ok(sessionTreeFor(join(lane, 'backend'), main)?.endsWith('wp-4'));
    assert.equal(sessionTreeFor(main, main), null);
    assert.equal(sessionTreeFor(dir, main), null);
    // 다른 저장소로는 넘기지 않는다
    const other = join(dir, 'other');
    mkdirSync(other);
    git(other, 'init', '-q');
    assert.equal(sessionTreeFor(other, main), null);
    // 등록된 worktree만: .git 파일을 위조해 레인의 git 디렉터리를 가리켜도 넘기지 않는다 (#372 reviewer, 그 폴더의 hook을 실행하게 된다)
    const forged = join(dir, 'forged');
    mkdirSync(forged);
    writeFileSync(join(forged, '.git'), `gitdir: ${join(main, '.git', 'worktrees', 'wp-4')}\n`);
    assert.equal(treeGitInfo(forged), null);
    assert.equal(sessionTreeFor(forged, main), null);
    // git 디렉터리가 공용 .git/worktrees 바로 아래가 아니면 (commondir만 맞춘 가짜) 넘기지 않는다
    const fake = join(dir, 'fake-gitdir');
    mkdirSync(fake);
    writeFileSync(join(fake, 'commondir'), join(main, '.git'));
    writeFileSync(join(fake, 'gitdir'), join(dir, 'forged2', '.git'));
    const forged2 = join(dir, 'forged2');
    mkdirSync(forged2);
    writeFileSync(join(forged2, '.git'), `gitdir: ${fake}\n`);
    assert.equal(sessionTreeFor(forged2, main), null);
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
});

test('레인 브랜치 머지 판정: 일반 머지·squash 머지 모두 머지됨, develop 밖 변경이 남으면 아님 (#375 Codex)', () => {
  const { dir, main } = repoWithLane();
  try {
    const c = (...a) => git(main, '-c', 'user.name=t', '-c', 'user.email=t@t', '-c', 'commit.gpgsign=false', ...a);
    const file = (name, text) => writeFileSync(join(main, name), text);
    // squash 머지: 커밋 둘을 develop에 한 커밋으로
    git(main, 'switch', '-q', '-c', 'feature/sq', 'develop');
    file('a.txt', 'a1\n');
    git(main, 'add', 'a.txt');
    c('commit', '-q', '-m', 'a1');
    file('b.txt', 'b\n');
    git(main, 'add', 'b.txt');
    c('commit', '-q', '-m', 'b');
    git(main, 'switch', '-q', 'develop');
    git(main, 'merge', '-q', '--squash', 'feature/sq');
    c('commit', '-q', '-m', 'sq (#1)');
    const noPr = { prMerged: () => false };
    assert.equal(branchMergedInto('feature/sq', 'develop', main, noPr), true);
    // squash 뒤 develop이 같은 파일을 더 고치면 git만으로는 판정할 수 없다 → 머지된 PR(GitHub)로 본다
    file('a.txt', 'a2\n');
    git(main, 'add', 'a.txt');
    c('commit', '-q', '-m', 'a2');
    assert.equal(branchMergedInto('feature/sq', 'develop', main, noPr), false);
    // 머지된 PR의 head가 지금 브랜치 끝과 같을 때만 머지됨 (#375 Codex)
    const mergedHead = git(main, 'rev-parse', 'feature/sq');
    const ghSays = { prMerged: (b, tip) => b === 'feature/sq' && tip === mergedHead };
    assert.equal(branchMergedInto('feature/sq', 'develop', main, ghSays), true);
    // 머지 뒤 같은 브랜치에 새 커밋을 올려 이어 가면(PR②) 그 PR 머지만으로는 끝난 레인이 아니다
    git(main, 'switch', '-q', 'feature/sq');
    file('e.txt', 'e\n');
    git(main, 'add', 'e.txt');
    c('commit', '-q', '-m', 'e (PR②)');
    git(main, 'switch', '-q', 'develop');
    assert.equal(branchMergedInto('feature/sq', 'develop', main, ghSays), false);
    // 일반 머지(조상)
    git(main, 'switch', '-q', '-c', 'feature/ff', 'develop');
    file('c.txt', 'c\n');
    git(main, 'add', 'c.txt');
    c('commit', '-q', '-m', 'c');
    git(main, 'switch', '-q', 'develop');
    c('merge', '-q', '--no-ff', '-m', 'Merge ff', 'feature/ff');
    assert.equal(branchMergedInto('feature/ff', 'develop', main, noPr), true);
    // 머지 안 된 변경이 있으면 아님
    git(main, 'switch', '-q', '-c', 'feature/open', 'develop');
    file('d.txt', 'd\n');
    git(main, 'add', 'd.txt');
    c('commit', '-q', '-m', 'd');
    git(main, 'switch', '-q', 'develop');
    assert.equal(branchMergedInto('feature/open', 'develop', main, noPr), false);
    assert.equal(branchMergedInto('feature/nope', 'develop', main, noPr), false);
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
});

test('레인 로컬 DB 이름: vibenote_<레인>, 하이픈은 밑줄 (bootRun과 같은 규칙)', () => {
  assert.equal(laneDbName('wp-4'), 'vibenote_wp_4');
  assert.equal(laneDbName('lanes'), 'vibenote_lanes');
  assert.match(LANE_DB_GRANT, /`vibenote\\_%`\.\*/);
});

test('레인 이름·포트·번호', () => {
  assert.equal(laneNameFor('WP-4'), 'wp-4');
  assert.equal(laneNameFor('F-26b2'), 'f-26b2');
  assert.equal(laneSlug('--Hello World!!'), 'hello-world');
  assert.equal(laneSlug('!!!'), null);
  assert.deepEqual(portsOf(0), { be: 8080, fe: 5173 });
  assert.equal(nextSlot([{ slot: 0 }, { slot: 1 }, { slot: null }, { slot: 3 }]), 2);
});

const ROADMAP = `# 로드맵
- 연도: 2026
## 항목

| ID | 담당 | 트랙 | 시작 | 끝 | 의존 | 할 일 | 모델 |
|---|---|---|---|---|---|---|---|
| WP-1 | A | 5 | 12/05 | 12/06 | - | 공개 범위 | Opus/high |
| WP-4 | A | 5 | 12/06 | 12/07 | - | 분석 요청 | Opus/high |
| WP-5 | A | 5 | 12/06 | 12/07 | WP-9 | 의존 대기 | Opus/high |
| WP-6 | A | 5 | 12/10 | 12/11 | - | 너무 먼 항목 | Opus/high |
| WP-9 | A | 5 | 12/01 | 12/02 | - | 의존 | Opus/high |
| WP-12 | B | 5 | 12/05 | 12/06 | - | 상대 항목 | Opus/high |
`;

test('레인 후보: 내 미완료·의존 끝남·2일 안에 시작·이 PC에서 열린 브랜치 아님', () => {
  const roadmap = parseRoadmap(ROADMAP);
  assert.deepEqual(roadmap.errors, []);
  const prs = [{ number: 1, state: 'OPEN', body: '', headRefName: 'feature/WP-9-x' }];
  const view = roadmapView(roadmap, roadmapStatus(roadmap.items, { prs, branches: ['feature/WP-4-x'] }), '2026-12-04');
  const trees = [{ main: true, branch: 'feature/WP-1-visibility' }];
  const ids = laneCandidates(view, 'dh', { trees }).map((c) => c.id);
  // WP-1은 메인에서 진행 중, WP-5는 WP-9 대기, WP-6은 12/10 시작, WP-12는 B, WP-9는 doing이라 이어 가기 후보
  assert.deepEqual(ids, ['WP-9', 'WP-4']);
  const four = laneCandidates(view, 'dh', { trees }).find((c) => c.id === 'WP-4');
  assert.equal(four.resume, true);
  assert.equal(four.task, '분석 요청');
  // PR 상태를 모르면 의존·완료를 판정할 수 없어 권하지 않는다 (진행 중 브랜치만 doing)
  const unknown = roadmapView(roadmap, roadmapStatus(roadmap.items, { prs: null, branches: [] }), '2026-12-04', { statusOk: false });
  assert.deepEqual(laneCandidates(unknown, 'dh', { trees }), []);
});

test('세션 시작 블록: 작업 트리 하나·후보 없음이면 없음, 상한 안이면 후보와 승인 안내', () => {
  const main = { root: '/r', main: true, lane: null, branch: 'feature/WP-1-x', ports: portsOf(0) };
  assert.deepEqual(sessionsBlock({ trees: [main] }), { context: null, banner: [] });
  const cand = [{ id: 'WP-4', track: '5', start: '2026-12-06', end: '2026-12-07', model: 'Opus/high', task: '분석 요청', resume: false }];
  const one = sessionsBlock({ trees: [main], candidates: cand, features: new Map([['/r', '**WP-1**']]) });
  assert.match(one.context, /WP-4 \[5\] 2026-12-06~2026-12-07/);
  assert.match(one.context, /사람 승인 뒤에만/);
  assert.match(one.context, /lane\.mjs new <ID> --open/);
  assert.match(one.context, /\*\*WP-1\*\*/);
  assert.deepEqual(one.banner, ['🧵 동시 레인 후보: WP-4 (승인 뒤 node scripts/lane.mjs new <ID> --open)']);
  // 상한에 닿으면 후보를 보이지 않고, 다른 세션을 건드리지 말라는 안내
  const lane = { root: '/r/.claude/worktrees/wp-4', main: false, lane: 'wp-4', branch: 'feature/WP-4-x', ports: portsOf(1) };
  const two = sessionsBlock({ trees: [main, lane], here: 'wp-4', candidates: cand, max: 2 });
  assert.doesNotMatch(two.context, /띄울 만한/);
  assert.match(two.context, /레인 wp-4 · feature\/WP-4-x · BE :8081 · FE :5174 ← 이 세션/);
  assert.match(two.context, /git switch/);
  assert.deepEqual(two.banner, ['🧵 wp-4 2/2']);
  const three = sessionsBlock({ trees: [main, lane, { ...lane, lane: 'x', ports: null }], here: null, max: 2 });
  assert.match(three.context, /상한 2개를 넘었다/);
  assert.match(three.context, /포트 미등록/);
});

test('transcript 폴더: 메인과 그 레인 worktree 것만, 메인이 맨 앞', () => {
  const home = mkdtempSync(join(tmpdir(), 'home-'));
  try {
    const mainRoot = 'C:\\w\\final';
    for (const n of ['C--w-final', 'C--w-final--claude-worktrees-wp-4', 'C--w-final-other', 'C--w-x']) mkdirSync(join(home, '.claude', 'projects', n), { recursive: true });
    const dirs = claudeProjectDirs({ home, mainRoot }).map((d) => d.split(/[\\/]/).pop());
    assert.deepEqual(dirs, ['C--w-final', 'C--w-final--claude-worktrees-wp-4']);
    assert.deepEqual(claudeProjectDirs({ home: join(home, 'none'), mainRoot }), []);
  } finally {
    rmSync(home, { recursive: true, force: true });
  }
});
