// V-3 AC4·AC5·AC13·AC15: 시연 6장면 E2E 스모크 스크립트 (scripts/demo.mjs, scripts/lib/demo/*)
// WP-14 AC1~AC5: 시연 모드 --demo (인자·계정·장면 목록·장면 넘김)
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdtempSync, readFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';
import { demoAccount, parseDemoArgs } from '../lib/demo/args.mjs';
import { createAdvanceGate } from '../lib/demo/gate.mjs';
import { isServerError, runScenes, unexpectedProblems } from '../lib/demo/runner.mjs';
import { ALLOWED_PROBLEMS, SCENES, scenesFor, withSecretHidden } from '../lib/demo/scenes.mjs';

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..', '..');

test('AC15 장면은 1~6 순서이고 이름은 시연 대본(확장 계획 1.4절)과 같다', () => {
  assert.deepEqual(
    SCENES.map((s) => `${s.no} ${s.name}`),
    ['1 문제', '2 분석 시작', '3 분석 워크스페이스', '4 개념 카드·퀴즈', '5 자소서 검증', '6 팀·대시보드'],
  );
  for (const s of SCENES) {
    assert.equal(typeof s.run, 'function', `장면 ${s.no} run`);
    assert.ok(Number.isInteger(s.timeoutMs) && s.timeoutMs >= 10_000, `장면 ${s.no} 상한`);
  }
  assert.equal(SCENES.find((s) => s.no === 2).timeoutMs, 180_000, 'AC5 장면 2(분석)는 180초');
});

test('AC5 장면 파일은 고정 시간 기다림(waitForTimeout·setTimeout·sleep)을 쓰지 않는다', () => {
  const src = readFileSync(join(ROOT, 'scripts', 'lib', 'demo', 'scenes.mjs'), 'utf8').replace(/\/\/.*$/gm, '');
  for (const banned of ['waitForTimeout', 'setTimeout', 'sleep(']) assert.ok(!src.includes(banned), `scenes.mjs에 ${banned}`);
});

test('AC15 인자: --ci·--scene·--base·--api, 기본 주소는 작업 트리 포트', () => {
  const ports = { fe: 5174, be: 8081 };
  // WP-14 AC1: --demo 전용 값이 더해졌다 (--ci에서는 기본값 그대로)
  assert.deepEqual(parseDemoArgs(['--ci'], ports), {
    mode: 'ci',
    scene: null,
    base: 'http://localhost:5174',
    api: 'http://localhost:8081',
    help: false,
    error: null,
    url: null,
    fallback: null,
    finale: null,
    waitSec: 90,
    slowMo: 300,
    record: false,
    auto: false,
    // DM-1: 자동 시연(--human) 값
    human: false,
    plan: 'loop',
    answer: 'voice', picks: null,
    progressSec: 10,
  });
  const o = parseDemoArgs(['--ci', '--scene', '3', '--base=http://x:1/', '--api', 'http://y:2'], ports);
  assert.equal(o.scene, 3);
  assert.equal(o.base, 'http://x:1');
  assert.equal(o.api, 'http://y:2');
  assert.match(parseDemoArgs(['--ci', '--scene', '7']).error, /1~6/);
  assert.match(parseDemoArgs([]).error, /--ci/);
  assert.match(parseDemoArgs(['--ci', '--demo']).error, /함께/);
  assert.match(parseDemoArgs(['--ci', '--base', 'x']).error, /http/);
  assert.match(parseDemoArgs(['--wat']).error, /알 수 없는/);
});

// WP-14 AC12: V-3의 "--demo는 WP-14에서 만든다, exit 2" 검사는 아래 WP14 AC1~AC4 검사로 바뀌었다
test('AC15 인자 오류는 exit 2', () => {
  const bad = spawnSync(process.execPath, ['scripts/demo.mjs', '--ci', '--scene', '9'], { cwd: ROOT, encoding: 'utf8' });
  assert.equal(bad.status, 2);
});

test('AC6 BE·FE가 없으면 장면을 시작하지 않고 안내 후 exit 2', () => {
  const r = spawnSync(process.execPath, ['scripts/demo.mjs', '--ci', '--base', 'http://127.0.0.1:9', '--api', 'http://127.0.0.1:9'], {
    cwd: ROOT,
    encoding: 'utf8',
    timeout: 30_000,
  });
  assert.equal(r.status, 2);
  assert.match(r.stdout, /응답하지 않습니다|playwright/);
  assert.doesNotMatch(r.stdout, /✅|❌ 1/);
});

test('AC13 콘솔 error·우리 API 5xx만 문제로 보고, 허용 목록은 이유가 있다', () => {
  const ctx = { base: 'http://localhost:5173', api: 'http://localhost:8080' };
  assert.equal(isServerError('http://localhost:5173/api/analyses', 500, ctx), true);
  assert.equal(isServerError('http://localhost:8080/api/x', 503, ctx), true);
  assert.equal(isServerError('http://localhost:5173/api/analyses', 404, ctx), false);
  assert.equal(isServerError('https://fonts.example/x', 500, ctx), false);
  assert.deepEqual(unexpectedProblems([{ text: 'a' }, { text: 'b' }], [{ pattern: /^a$/, reason: 'x' }]), [{ text: 'b' }]);
  for (const a of ALLOWED_PROBLEMS) {
    assert.ok(a.pattern instanceof RegExp, '허용 항목 pattern');
    assert.ok(typeof a.reason === 'string' && a.reason.length >= 10, `허용 항목 이유: ${a.pattern}`);
  }
});

/** runScenes용 가짜 page: 이벤트 등록과 스크린샷만 흉내 낸다 */
const fakePage = () => ({ on() {}, screenshot: async () => {} });
const runFake = async (scenes) => {
  const lines = [];
  const ok = await runScenes({
    page: fakePage(),
    scenes,
    ctx: { base: 'http://fe', api: 'http://be' },
    allow: [],
    outDir: mkdtempSync(join(tmpdir(), 'v3-demo-')),
    log: (l) => lines.push(l),
  });
  return {
    ok,
    heads: lines.filter((l) => /^(✅|❌|⏭)/.test(l)).map((l) => l.split(' (')[0]),
  };
};

test('AC4 앞 장면이 실패하면 그 장면에 기대는 장면(needs)만 건너뛰고 나머지는 돈다', async () => {
  const pass = async () => {};
  const fail = async () => {
    throw new Error('분석 실패');
  };
  const r = await runFake([
    { no: 2, name: '분석', timeoutMs: 1000, run: fail },
    { no: 3, name: '워크스페이스', timeoutMs: 1000, needs: [2], run: pass },
    { no: 6, name: '팀', timeoutMs: 1000, run: pass },
  ]);
  assert.equal(r.ok, false);
  assert.deepEqual(r.heads, ['❌ 2 분석', '⏭ 3 워크스페이스', '✅ 6 팀']);
});

test('AC4 상한을 넘으면 그 장면이 같은 화면에서 계속 돌 수 있어 남은 장면을 모두 건너뛴다', async () => {
  const r = await runFake([
    { no: 1, name: '느림', timeoutMs: 30, run: () => new Promise(() => {}) },
    { no: 6, name: '팀', timeoutMs: 1000, run: async () => {} },
  ]);
  assert.equal(r.ok, false);
  assert.deepEqual(r.heads, ['❌ 1 느림', '⏭ 6 팀']);
});

test('AC4 장면 3~5는 장면 2(분석)에 기댄다', () => {
  for (const no of [3, 4, 5]) assert.deepEqual(SCENES.find((s) => s.no === no).needs, [2], `장면 ${no}`);
  for (const no of [1, 2, 6]) assert.equal(SCENES.find((s) => s.no === no).needs, undefined, `장면 ${no}`);
});

// ── WP-14 시연 모드 (docs/specs/WP-14-demo-mode.md) ──

const DEMO_OK = ['--demo', '--url', 'https://github.com/o/r', '--fallback', '12'];

test('WP14 AC1 --demo 인자: 주소·사전 분석·마무리·기다림·slowMo·녹화·자동 넘김, 기본값', () => {
  const o = parseDemoArgs([
    '--demo',
    '--url',
    'https://github.com/o/r',
    '--fallback',
    '12',
    '--finale',
    '34',
    '--wait',
    '60',
    '--slow',
    '200',
    '--record',
    '--auto',
  ]);
  assert.equal(o.error, null);
  assert.deepEqual(
    {
      mode: o.mode,
      url: o.url,
      fallback: o.fallback,
      finale: o.finale,
      waitSec: o.waitSec,
      slowMo: o.slowMo,
      record: o.record,
      auto: o.auto,
    },
    {
      mode: 'demo',
      url: 'https://github.com/o/r',
      fallback: 12,
      finale: 34,
      waitSec: 60,
      slowMo: 200,
      record: true,
      auto: true,
    },
  );
  const d = parseDemoArgs(DEMO_OK);
  assert.equal(d.error, null);
  assert.deepEqual([d.finale, d.waitSec, d.slowMo, d.record, d.auto], [null, 90, 300, false, false]);
  assert.equal(parseDemoArgs([...DEMO_OK, '--url=https://github.com/o/r2']).url, 'https://github.com/o/r2');
});

test('WP14 AC2 --demo 인자 오류와 --ci에 시연 전용 인자', () => {
  const err = (argv) => parseDemoArgs(argv).error;
  assert.match(err(['--demo', '--fallback', '12']), /--url/);
  assert.match(err(['--demo', '--url', 'https://gitlab.com/o/r', '--fallback', '12']), /GitHub/);
  assert.match(err(['--demo', '--url', 'github.com/o/r', '--fallback', '12']), /GitHub/);
  assert.match(err(['--demo', '--url', 'https://github.com/o/r']), /--fallback/);
  assert.match(err(['--demo', '--url', 'https://github.com/o/r', '--fallback', '0']), /--fallback/);
  assert.match(err([...DEMO_OK, '--finale', 'x']), /--finale/);
  assert.match(err([...DEMO_OK, '--wait', '5']), /--wait/);
  assert.match(err([...DEMO_OK, '--wait', '601']), /--wait/);
  assert.match(err([...DEMO_OK, '--slow', '-1']), /--slow/);
  for (const extra of [
    ['--url', 'https://github.com/o/r'],
    ['--fallback', '1'],
    ['--finale', '1'],
    ['--wait', '60'],
    ['--slow', '0'],
    ['--record'],
    ['--auto'],
  ]) {
    assert.match(err(['--ci', ...extra]), /--demo/, `--ci ${extra[0]}`);
  }
  assert.equal(parseDemoArgs([...DEMO_OK, '--scene', '7']).scene, 7);
  assert.match(err([...DEMO_OK, '--scene', '8']), /1~7/);
  assert.match(err(['--ci', '--scene', '7']), /1~6/);
  const r = spawnSync(process.execPath, ['scripts/demo.mjs', '--demo', '--fallback', '1'], { cwd: ROOT, encoding: 'utf8' });
  assert.equal(r.status, 2);
  assert.match(r.stdout, /--url/);
});

test('WP14 AC3 시연 계정은 DEMO_EMAIL·DEMO_PASSWORD 환경변수, 없으면 안내하고 exit 2 (비밀번호는 출력하지 않는다)', () => {
  assert.match(demoAccount({}).error, /DEMO_EMAIL/);
  assert.match(demoAccount({ DEMO_EMAIL: 'a@b.c' }).error, /DEMO_PASSWORD/);
  assert.deepEqual(demoAccount({ DEMO_EMAIL: ' a@b.c ', DEMO_PASSWORD: 'pw' }), { account: { email: 'a@b.c', password: 'pw' }, error: null });
  const env = { ...process.env, DEMO_PASSWORD: 'Secret-Pw-123' };
  delete env.DEMO_EMAIL;
  const r = spawnSync(process.execPath, ['scripts/demo.mjs', ...DEMO_OK], {
    cwd: ROOT,
    encoding: 'utf8',
    env,
  });
  assert.equal(r.status, 2);
  assert.match(r.stdout, /DEMO_EMAIL/);
  assert.doesNotMatch(r.stdout + r.stderr, /Secret-Pw-123/);
});

test('WP14 AC4 장면 목록: --ci는 1~6, --demo는 1~6 + 7 마무리', () => {
  assert.deepEqual(
    scenesFor('ci').map((s) => s.no),
    [1, 2, 3, 4, 5, 6],
  );
  assert.equal(scenesFor('ci'), SCENES);
  const demo = scenesFor('demo', { waitSec: 60 });
  assert.deepEqual(
    demo.map((s) => `${s.no} ${s.name}`),
    [...SCENES.map((s) => `${s.no} ${s.name}`), '7 마무리'],
  );
  for (const s of demo) {
    assert.equal(typeof s.run, 'function', `장면 ${s.no} run`);
    assert.ok(Number.isInteger(s.timeoutMs) && s.timeoutMs >= 10_000, `장면 ${s.no} 상한`);
  }
  // 장면 2는 --wait 뒤 사전 분석으로 넘어갈 시간까지 상한에 든다
  assert.ok(demo.find((s) => s.no === 2).timeoutMs > 60_000);
  assert.ok(scenesFor('demo', { waitSec: 300 }).find((s) => s.no === 2).timeoutMs > 300_000);
  // 시연 장면 2·3·5·6은 시연용 동작이다 (--ci 동작과 다른 함수)
  for (const no of [2, 3, 5, 6]) assert.notEqual(demo.find((s) => s.no === no).run, SCENES.find((s) => s.no === no).run, `장면 ${no}`);
  // 장면 6은 같은 계정이라 장면 2에 기대지 않는다. 마무리는 --finale이 없으면 건너뛴다(실패 아님)
  assert.equal(demo.find((s) => s.no === 6).needs, undefined);
});

test('WP14 AC4 마무리 장면은 --finale이 없으면 건너뛴다고 알리고 통과한다', async () => {
  const finale = scenesFor('demo').find((s) => s.no === 7);
  const lines = [];
  await finale.run({ goto: () => assert.fail('화면을 열면 안 된다') }, { finale: null, log: (l) => lines.push(l) });
  assert.match(lines.join('\n'), /--finale이 없어 건너뜀/);
});

test('WP14 AC5 장면 넘김: 기다릴 때만 신호를 받고, 기다리지 않을 때 신호는 버리며, auto면 바로 넘어간다', async () => {
  const gate = createAdvanceGate();
  gate.signal(); // 장면 도중 잘못 누른 PageDown → 버린다
  let passed = false;
  const waiting = gate.wait().then(() => {
    passed = true;
  });
  await Promise.resolve();
  assert.equal(passed, false, '기다리기 전 신호로 넘어가면 안 된다');
  assert.equal(gate.waiting, true);
  gate.signal();
  await waiting;
  assert.equal(passed, true);
  assert.equal(gate.waiting, false);
  const auto = createAdvanceGate({ auto: true });
  await auto.wait(); // 바로 끝난다
  assert.equal(auto.waiting, false);
});

test('WP14 AC3 로그인 동작이 실패해도 오류 메시지·stack에 비밀번호가 남지 않는다 (Playwright fill 로그, 리뷰 반영)', async () => {
  const secret = 'Secret-Pw-123';
  await assert.rejects(
    withSecretHidden(secret, async () => {
      const e = new Error(`locator.fill: Timeout\nCall log:\n  fill("${secret}")`);
      throw e;
    }),
    (e) => {
      assert.doesNotMatch(String(e.message) + String(e.stack), /Secret-Pw-123/);
      assert.match(e.message, /fill\("\*\*\*"\)/);
      return true;
    },
  );
  assert.equal(await withSecretHidden(secret, async () => 'ok'), 'ok');
});

test('WP14 AC5 브라우저가 닫히면(close) 기다림이 풀리고 이후 기다림도 바로 끝난다 (리뷰 반영)', async () => {
  const gate = createAdvanceGate();
  const waiting = gate.wait();
  gate.close();
  await waiting;
  await gate.wait();
  assert.equal(gate.waiting, false);
});

test('WP14 AC11 시연(stopOnTimeout false)은 상한을 넘어도 화면을 되돌리고 다음 장면을 돈다 (리뷰 반영)', async () => {
  const lines = [];
  let reset = 0;
  const ok = await runScenes({
    page: fakePage(),
    scenes: [
      { no: 3, name: '느림', timeoutMs: 30, run: () => new Promise(() => {}) },
      { no: 4, name: '카드', timeoutMs: 1000, needs: [3], run: async () => {} },
      { no: 6, name: '팀', timeoutMs: 1000, run: async () => {} },
    ],
    ctx: { base: 'http://fe', api: 'http://be' },
    allow: [],
    outDir: mkdtempSync(join(tmpdir(), 'wp14-demo-')),
    log: (l) => lines.push(l),
    stopOnTimeout: false,
    reset: async () => {
      reset++;
    },
  });
  assert.equal(ok, false);
  assert.deepEqual(
    lines.filter((l) => /^(✅|❌|⏭)/.test(l)).map((l) => l.split(' (')[0]),
    ['❌ 3 느림', '⏭ 4 카드', '✅ 6 팀'],
  );
  assert.equal(reset, 1);
});

test('WP14 AC11 상한을 넘은 장면의 늦은 동작은 다음 장면 페이지를 건드리지 않는다: reset이 준 새 페이지에서 이어 간다 (Codex #483)', async () => {
  const page1 = { ...fakePage(), name: 'p1', touched: 0 };
  const page2 = { ...fakePage(), name: 'p2', touched: 0 };
  let seen = null;
  let lateDone;
  const late = new Promise((r) => (lateDone = r));
  const ok = await runScenes({
    page: page1,
    scenes: [
      {
        no: 3,
        name: '느림',
        timeoutMs: 20,
        // 상한 뒤 늦게 풀려 그 장면의 page를 건드린다
        run: (page) => new Promise((r) => setTimeout(() => (page.touched++, lateDone(), r()), 80)),
      },
      {
        no: 6,
        name: '팀',
        timeoutMs: 1000,
        run: async (page) => {
          seen = page.name;
          await late;
        },
      },
    ],
    ctx: { base: 'http://fe', api: 'http://be' },
    allow: [],
    outDir: mkdtempSync(join(tmpdir(), 'wp14-iso-')),
    log: () => {},
    stopOnTimeout: false,
    reset: async () => page2,
  });
  assert.equal(ok, false);
  assert.equal(seen, 'p2', '다음 장면은 새 페이지에서 돈다');
  assert.equal(page1.touched, 1);
  assert.equal(page2.touched, 0, '늦은 동작이 새 페이지를 건드리면 안 된다');
});
