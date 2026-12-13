// #229: session-start·statusline hook을 실제로 띄워 본다 (그동안 단위 테스트와 소스 문자열 검사로만 확인했다).
// 임시 저장소를 VIBENOTE_ROOT로 넘겨 hook이 실제 저장소의 .harness(peer-watch 기준·상태 캐시)를 건드리지 않게 한다.
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { copyFileSync, existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join, resolve } from 'node:path';
import { after, test } from 'node:test';
import { fileURLToPath } from 'node:url';
import { REPO_ROOT, ROOT, rootFor } from '../lib/common.mjs';

// git hook(커밋 테스트 게이트) 안에서 돌면 GIT_DIR·GIT_INDEX_FILE이 실제 저장소를 가리킨다.
// 그대로 두면 임시 저장소의 git과 띄운 hook이 실제 저장소를 건드리므로 지운다 (#319, sync.test.mjs 상단과 같음)
for (const key of Object.keys(process.env)) if (key.startsWith('GIT_')) delete process.env[key];

const HOOKS = fileURLToPath(new URL('../../.claude/hooks/', import.meta.url));
const BRANCH = 'feature/HP-6b-hook-test';
const NOW_BODY = [
  '# NOW — 김동환 현재 작업 스냅샷',
  '',
  '> 테스트용',
  '갱신: 2026-12-04 12:00 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/HP-6b-hook-test',
  '',
  '## 현재 기능',
  '',
  '**훅 통합 테스트 기능** · 브랜치 `feature/HP-6b-hook-test`',
  '',
  '## 바로 다음 할 일',
  '1. 테스트',
  '',
].join('\n');

const temps = [];
after(() => {
  // hook이 띄운 외부 명령(멈춘 Docker의 docker info 등)이 아직 이 폴더를 쥐고 있으면 Windows에서 EPERM이 난다.
  // 정리 실패는 테스트 결과가 아니므로 몇 번 다시 해 보고 남긴다 (HP-6a, #278 계열)
  for (const d of temps) {
    try {
      rmSync(d, { recursive: true, force: true, maxRetries: 5, retryDelay: 200 });
    } catch {
      // OS 임시 폴더라 다음 정리 때 지워진다
    }
  }
});

const run = (cmd, args, cwd) => spawnSync(cmd, args, { cwd, encoding: 'utf8', windowsHide: true });

/** 등록된 PC(dh-home)·내 NOW·브랜치가 있는 최소 저장소 */
function tempRepo() {
  const dir = mkdtempSync(join(tmpdir(), 'vibenote-hook-'));
  temps.push(dir);
  run('git', ['init', '-q', '-b', BRANCH], dir);
  run('git', ['config', 'user.name', 'whans1996'], dir);
  run('git', ['config', 'user.email', 'test@example.com'], dir);
  run('git', ['config', 'commit.gpgsign', 'false'], dir);
  for (const sub of ['docs/handoff', 'scripts/lib', '.harness']) mkdirSync(join(dir, sub), { recursive: true });
  copyFileSync(join(ROOT, 'scripts', 'lib', 'pcs.json'), join(dir, 'scripts', 'lib', 'pcs.json'));
  writeFileSync(join(dir, 'docs', 'handoff', 'NOW-dh.md'), NOW_BODY);
  writeFileSync(join(dir, '.harness', 'pc.json'), JSON.stringify({ id: 'dh-home' }));
  writeFileSync(join(dir, '.gitignore'), '.harness/\n');
  run('git', ['add', '-A'], dir);
  run('git', ['commit', '-q', '--no-verify', '-m', 'chore: init'], dir);
  return dir;
}

/** hook 실행 env: VIBENOTE_ROOT만 바꾸고, noPath면 PATH(Windows는 Path)를 비운다 */
function hookEnv(root, { noPath = false, extra = {} } = {}) {
  const env = { ...process.env, VIBENOTE_ROOT: root, ...extra };
  if (noPath) {
    for (const k of Object.keys(env)) if (/^path$/i.test(k)) delete env[k];
    env.PATH = join(root, 'no-bin');
  }
  return env;
}


test('session-start: 예산 0초로 띄워도 30초 안에 JSON을 내고 NOW를 주입하며, 건너뛴 단계를 알린다 (#229, H-5)', () => {
  const root = tempRepo();
  const start = Date.now();
  const r = spawnSync(process.execPath, [join(HOOKS, 'session-start.mjs')], {
    cwd: root,
    input: JSON.stringify({ source: 'startup' }),
    encoding: 'utf8',
    windowsHide: true,
    // 실제 hook 제한(settings 15초)보다 넓게 둔다: 병렬 전체 테스트 부하에서 24~28초까지 늘어난 적이 있다 (단독 10~13초, #482).
    // 고정 비용 자체를 줄이는 일은 #482에서 한다
    timeout: 30_000,
    env: hookEnv(root, { extra: { VIBENOTE_SESSION_BUDGET_MS: '0' } }),
  });
  const ms = Date.now() - start;
  assert.equal(r.status, 0, r.stderr);
  assert.ok(ms < 30_000, `${ms}ms`);
  const out = JSON.parse(r.stdout);
  const ctx = out.hookSpecificOutput.additionalContext;
  assert.equal(out.hookSpecificOutput.hookEventName, 'SessionStart');
  assert.match(ctx, /## docs\/handoff\/NOW-dh\.md \(내 작업\)\n# NOW — 김동환/);
  assert.match(ctx, /훅 통합 테스트 기능/);
  assert.match(ctx, /- 브랜치: feature\/HP-6b-hook-test/);
  // 남은 시간으로 고르는 동기 단계는 늘 건너뛴다 (gh·환경 점검은 0ms 타이머와 경주라 PC마다 다르다)
  assert.match(ctx, /세션 시작 시간 예산\(0초\)이 모자라 건너뛴 것: [^\n]*상대 NOW 원격 조회/);
  // 사람 배너: 누구·어느 PC·브랜치·내 작업
  assert.match(out.systemMessage, /^\[왜이코드\] 👤 김동환 · 🖥️ [^\n]*\(dh-home\) · 🌿 feature\/HP-6b-hook-test/);
  assert.match(out.systemMessage, /내 작업: \*\*훅 통합 테스트 기능\*\*/);
  // 임시 저장소의 NOW·브랜치가 보이고 peer-watch 기준도 그쪽에 썼다 = ROOT가 임시 저장소다
  // (실제 저장소 파일의 수정 시각은 비교하지 않는다: 같은 체크아웃의 다른 세션·표시줄 새로 고침이 쓰면 우연히 실패한다)
  assert.ok(existsSync(join(root, '.harness', 'peer-watch.json')));
});

test('statusline: PATH에서 git·gh가 없어도 캐시로 두 줄을 낸다 (#229, HX-6)', () => {
  const root = tempRepo();
  const at = Date.now();
  // 캐시가 새것이면 새로 고침(백그라운드 gh)을 띄우지 않는다
  writeFileSync(
    join(root, '.harness', 'status.json'),
    JSON.stringify({
      pr: { branch: BRANCH, at, number: 7, state: 'OPEN', ci: 'pass' },
      roadmap: { branch: BRANCH, at, key: 'dh', next: { id: 'HP-6b', end: '2099-12-06', state: 'doing', here: true }, handoff: null },
    }),
  );
  const r = spawnSync(process.execPath, [join(HOOKS, 'statusline.mjs')], {
    cwd: root,
    input: JSON.stringify({ model: { display_name: 'Opus' }, effort: { level: 'medium' } }),
    encoding: 'utf8',
    windowsHide: true,
    timeout: 10_000,
    env: hookEnv(root, { noPath: true }),
  });
  assert.equal(r.status, 0, r.stderr);
  const lines = r.stdout.trimEnd().split('\n');
  assert.equal(lines.length, 2, r.stdout);
  assert.match(lines[0], /^🤖 Opus medium · 👤 김동환 🖥️ dh-home · 🌿 feature\/HP-6b-hook-test/);
  assert.match(lines[1], /^🔀 PR #7 CI ✅ · 🗺️ HP-6b 🔨 ~12\/06/);
  // 캐시가 새것이라 새로 고침 표시(refreshingAt)를 쓰지 않았다
  assert.equal(JSON.parse(readFileSync(join(root, '.harness', 'status.json'), 'utf8')).refreshingAt, undefined);
});

test('VIBENOTE_ROOT는 Claude Code hook 스크립트만 받는다: git hook·다른 스크립트로 검사를 다른 저장소에 돌릴 수 없다 (#229 reviewer)', () => {
  const env = { VIBENOTE_ROOT: 'elsewhere' };
  assert.equal(rootFor(env, join(REPO_ROOT, '.claude', 'hooks', 'session-start.mjs')), resolve('elsewhere'));
  assert.equal(rootFor(env, '/r/.claude/hooks/statusline.mjs'), resolve('elsewhere'));
  for (const script of [join(REPO_ROOT, '.githooks', 'commit-msg.mjs'), join(REPO_ROOT, '.githooks', 'pre-push.mjs'), join(REPO_ROOT, 'scripts', 'verify.mjs'), '/x/.claude/hooks/sub/a.mjs', '']) {
    assert.equal(rootFor(env, script), REPO_ROOT, script);
  }
  assert.equal(rootFor({}, join(REPO_ROOT, '.claude', 'hooks', 'session-start.mjs')), REPO_ROOT);
  // 실제 프로세스: node로 다른 스크립트를 띄우면 VIBENOTE_ROOT를 줘도 이 저장소다
  const r = spawnSync(process.execPath, ['--input-type=module', '-e', "import('./scripts/lib/common.mjs').then((m) => console.log(m.ROOT))"], {
    cwd: REPO_ROOT,
    encoding: 'utf8',
    windowsHide: true,
    env: { ...process.env, VIBENOTE_ROOT: tmpdir() },
  });
  assert.equal(r.stdout.trim(), REPO_ROOT);
  assert.equal(ROOT, REPO_ROOT);
});
