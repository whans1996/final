// V-3 AC4·AC5·AC13·AC15: 시연 6장면 E2E 스모크 스크립트 (scripts/demo.mjs, scripts/lib/demo/*)
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdtempSync, readFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';
import { parseDemoArgs } from '../lib/demo/args.mjs';
import { isServerError, runScenes, unexpectedProblems } from '../lib/demo/runner.mjs';
import { ALLOWED_PROBLEMS, SCENES } from '../lib/demo/scenes.mjs';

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
  assert.deepEqual(parseDemoArgs(['--ci'], ports), { mode: 'ci', scene: null, base: 'http://localhost:5174', api: 'http://localhost:8081', help: false, error: null });
  const o = parseDemoArgs(['--ci', '--scene', '3', '--base=http://x:1/', '--api', 'http://y:2'], ports);
  assert.equal(o.scene, 3);
  assert.equal(o.base, 'http://x:1');
  assert.equal(o.api, 'http://y:2');
  assert.match(parseDemoArgs(['--ci', '--scene', '7']).error, /1~6/);
  assert.match(parseDemoArgs([]).error, /--ci/);
  assert.match(parseDemoArgs(['--ci', '--demo']).error, /함께/);
  assert.match(parseDemoArgs(['--ci', '--base', 'x']).error, /http/);
  assert.match(parseDemoArgs(['--wat']).error, /알 수 없는/);
  assert.equal(parseDemoArgs(['--demo']).mode, 'demo');
});

test('AC15 --demo는 WP-14 전까지 안내하고 exit 2, 인자 오류도 exit 2', () => {
  const demo = spawnSync(process.execPath, ['scripts/demo.mjs', '--demo'], { cwd: ROOT, encoding: 'utf8' });
  assert.equal(demo.status, 2);
  assert.match(demo.stdout, /WP-14/);
  const bad = spawnSync(process.execPath, ['scripts/demo.mjs', '--ci', '--scene', '9'], { cwd: ROOT, encoding: 'utf8' });
  assert.equal(bad.status, 2);
});

test('AC6 BE·FE가 없으면 장면을 시작하지 않고 안내 후 exit 2', () => {
  const r = spawnSync(process.execPath, ['scripts/demo.mjs', '--ci', '--base', 'http://127.0.0.1:9', '--api', 'http://127.0.0.1:9'], { cwd: ROOT, encoding: 'utf8', timeout: 30_000 });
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
  const ok = await runScenes({ page: fakePage(), scenes, ctx: { base: 'http://fe', api: 'http://be' }, allow: [], outDir: mkdtempSync(join(tmpdir(), 'v3-demo-')), log: (l) => lines.push(l) });
  return { ok, heads: lines.filter((l) => /^(✅|❌|⏭)/.test(l)).map((l) => l.split(' (')[0]) };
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
