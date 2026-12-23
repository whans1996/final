// #372 동시 세션 레인: hook 진입점(run.mjs) 넘기기와 레인 세션의 가드를 실제 프로세스로 띄워 본다 (reviewer 지적).
// 임시 저장소(메인 + .claude/worktrees/wp-4 레인)를 VIBENOTE_ROOT로 넘겨 실제 저장소의 .harness를 건드리지 않는다.
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { after, test } from 'node:test';
import { fileURLToPath } from 'node:url';

// git hook 안에서 돌면 GIT_DIR 등이 실제 저장소를 가리킨다 (sync.test.mjs 상단과 같음)
for (const key of Object.keys(process.env)) if (key.startsWith('GIT_')) delete process.env[key];

const HOOKS = fileURLToPath(new URL('../../.claude/hooks/', import.meta.url));
const temps = [];
after(() => {
  for (const d of temps) {
    try {
      rmSync(d, { recursive: true, force: true, maxRetries: 5, retryDelay: 200 });
    } catch {
      // OS 임시 폴더라 다음 정리 때 지워진다
    }
  }
});

const git = (cwd, ...args) => {
  const r = spawnSync('git', args, { cwd, encoding: 'utf8', windowsHide: true });
  assert.equal(r.status, 0, `git ${args.join(' ')}: ${r.stderr}`);
};

/** dh PC로 등록된 메인 + 레인 wp-4. 레인 트리의 guard-files hook은 "FAKE"를 내고 막는 가짜다 (넘기기 확인용) */
function repoWithLane() {
  const dir = mkdtempSync(join(tmpdir(), 'lanes-hooks-'));
  temps.push(dir);
  const main = join(dir, 'repo');
  mkdirSync(join(main, '.claude', 'hooks'), { recursive: true });
  git(main, 'init', '-q', '-b', 'develop');
  writeFileSync(join(main, '.claude', 'hooks', 'guard-files.mjs'), "process.stderr.write('FAKE ' + process.cwd());\nprocess.exit(2);\n");
  writeFileSync(join(main, '.gitignore'), '.harness/\ndata/raw/\n');
  git(main, 'add', '-A');
  git(main, '-c', 'user.name=t', '-c', 'user.email=t@t', '-c', 'commit.gpgsign=false', 'commit', '-q', '--no-verify', '-m', 'init');
  const lane = join(main, '.claude', 'worktrees', 'wp-4');
  git(main, 'worktree', 'add', '-q', '-b', 'feature/WP-4-x', lane);
  // PC 등록은 메인 작업 트리 .harness에만 있다 (레인은 공유)
  mkdirSync(join(main, '.harness'));
  writeFileSync(join(main, '.harness', 'pc.json'), JSON.stringify({ id: 'dh-home' }));
  const evalFile = join(main, 'data', 'raw', 'eval', 'sets.json');
  mkdirSync(join(main, 'data', 'raw', 'eval'), { recursive: true });
  writeFileSync(evalFile, '{}');
  return { main, lane, evalFile };
}

/** hook 하나를 root 저장소 기준으로 띄운다 */
function runHook(file, args, root, input, extra = {}) {
  const env = { ...process.env, VIBENOTE_ROOT: root, ...extra };
  delete env.VIBENOTE_HOOK_RELAYED;
  Object.assign(env, extra);
  return spawnSync(process.execPath, [join(HOOKS, file), ...args], { cwd: root, input: JSON.stringify(input), encoding: 'utf8', env, windowsHide: true });
}

test('run.mjs: cwd가 레인이면 그 트리의 hook을 실행하고 종료 코드(가드 차단 2)를 그대로 돌려준다', () => {
  const { main, lane } = repoWithLane();
  const input = { tool_name: 'Read', tool_input: { file_path: join(lane, 'a.md') }, cwd: join(lane, 'frontend') };
  const r = runHook('run.mjs', ['guard-files'], main, input);
  assert.equal(r.status, 2, r.stderr);
  assert.match(r.stderr, /FAKE/);
  // 넘겨받은 쪽(VIBENOTE_HOOK_RELAYED)은 다시 넘기지 않고 이 저장소의 hook을 실행한다 → 평범한 읽기는 통과
  const relayed = runHook('run.mjs', ['guard-files'], main, input, { VIBENOTE_HOOK_RELAYED: '1' });
  assert.equal(relayed.status, 0, relayed.stderr);
  // cwd가 메인이면 넘기지 않는다
  const here = runHook('run.mjs', ['guard-files'], main, { ...input, cwd: main });
  assert.equal(here.status, 0, here.stderr);
  // 모르는 hook 이름은 세션을 막지 않는다
  assert.equal(runHook('run.mjs', ['../x'], main, input).status, 0);
});

test('레인 세션의 eval 가드: 메인 작업 트리의 data/raw/eval을 막는다 (파일 도구·셸)', () => {
  const { lane, evalFile } = repoWithLane();
  const read = runHook('guard-files.mjs', [], lane, { tool_name: 'Read', tool_input: { file_path: evalFile }, cwd: lane });
  assert.equal(read.status, 2, read.stderr);
  const cat = runHook('guard-bash.mjs', [], lane, { tool_name: 'Bash', tool_input: { command: `cat "${evalFile.replace(/\\/g, '/')}"` }, cwd: lane });
  assert.equal(cat.status, 2, cat.stderr);
});

test('다른 작업 트리 쓰기: 레인 세션은 메인 NOW를, 메인 세션은 레인 NOW를 덮어쓰지 않는다', () => {
  const { main, lane } = repoWithLane();
  const write = (root, file) => runHook('guard-files.mjs', [], root, { tool_name: 'Write', tool_input: { file_path: file, content: 'x' }, cwd: root });
  assert.equal(write(lane, join(main, 'docs', 'handoff', 'NOW-dh.md')).status, 2);
  assert.equal(write(main, join(lane, 'docs', 'handoff', 'NOW-dh.wp-4.md')).status, 2);
  assert.equal(write(lane, join(lane, 'docs', 'handoff', 'NOW-dh.wp-4.md')).status, 0);
  assert.equal(write(main, join(main, 'frontend', 'a.js')).status, 0);
});
