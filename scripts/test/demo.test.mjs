// V-3 AC4·AC5·AC13·AC15: 시연 6장면 E2E 스모크 스크립트 (scripts/demo.mjs, scripts/lib/demo/*)
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';
import { parseDemoArgs } from '../lib/demo/args.mjs';
import { isServerError, unexpectedProblems } from '../lib/demo/runner.mjs';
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
