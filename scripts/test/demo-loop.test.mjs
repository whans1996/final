// 학습 루프 시연 8장면 (UX-18 AC21, docs/specs/UX-18-way-map-ui.md 7절)
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { test } from 'node:test';
import { ROOT } from '../lib/common.mjs';
import { parseDemoArgs } from '../lib/demo/args.mjs';
import { SceneSkipped, createControls } from '../lib/demo/gate.mjs';
import { GRADE_LIMIT_MS, LOOP_PLAN } from '../lib/demo/plan-loop.mjs';
import { TOTAL_TARGET_SEC } from '../lib/demo/plan.mjs';

const DEMO_OK = ['--demo', '--url', 'https://github.com/o/r', '--fallback', '12', '--auto', '--human'];
const SRC = readFileSync(join(ROOT, 'scripts', 'lib', 'demo', 'plan-loop.mjs'), 'utf8').replace(/\/\/.*$/gm, '');

test('UX18 AC21 8장면이고 예산 합계는 240초, 말하는 장면이 가장 길다', () => {
  assert.deepEqual(LOOP_PLAN.map((s) => s.no), [1, 2, 3, 4, 5, 6, 7, 8]);
  assert.equal(LOOP_PLAN.reduce((a, s) => a + s.budgetSec, 0), TOTAL_TARGET_SEC);
  assert.equal(LOOP_PLAN[6].budgetSec, Math.max(...LOOP_PLAN.map((s) => s.budgetSec)));
});

test('UX18 AC21 장면 2는 분석을 요청하지 않는다 (AI 요금 없음), 주소 이동은 첫 화면과 예비뿐', () => {
  assert.doesNotMatch(SRC, /name: '분석 요청'|input\[name=consent\]/);
  assert.ok((SRC.match(/h\.goto\(/g) || []).length <= 3);
});

test('UX18 AC21 대본·답 방식 고르기: 기본은 학습 루프와 음성, --human에서만', () => {
  const o = parseDemoArgs(DEMO_OK);
  assert.deepEqual([o.error, o.plan, o.answer], [null, 'loop', 'voice']);
  const c = parseDemoArgs([...DEMO_OK, '--plan', 'classic', '--answer=text']);
  assert.deepEqual([c.error, c.plan, c.answer], [null, 'classic', 'text']);
  assert.equal(parseDemoArgs([...DEMO_OK, '--scene', '8']).error, null);
  assert.match(parseDemoArgs([...DEMO_OK, '--plan', 'classic', '--scene', '8']).error, /1~7/);
  assert.match(parseDemoArgs([...DEMO_OK, '--plan', 'x']).error, /loop·classic/);
  assert.match(parseDemoArgs(['--demo', '--url', 'https://github.com/o/r', '--fallback', '1', '--plan', 'loop']).error, /--human/);
});

test('UX18 AC21 확인 문제에서 고를 번호(--picks)는 1부터 쉼표로, --human에서만', () => {
  assert.equal(parseDemoArgs(DEMO_OK).picks, null);
  const o = parseDemoArgs([...DEMO_OK, '--picks', '2,1,1']);
  assert.deepEqual([o.error, o.picks], [null, [2, 1, 1]]);
  for (const bad of ['', '0,1', 'a', '1,,2']) assert.match(parseDemoArgs([...DEMO_OK, `--picks=${bad}`]).error, /--picks/);
  assert.match(parseDemoArgs(['--demo', '--url', 'https://github.com/o/r', '--fallback', '1', '--picks', '1']).error, /--human/);
  assert.match(SRC, /data-choice="\$\{\(ctx\.picks/);
});

test('UX18 AC21 채점은 실측(15.7초)보다 넉넉히 기다린 뒤 예전 결과로 넘어간다', () => {
  assert.ok(GRADE_LIMIT_MS >= 20_000 && GRADE_LIMIT_MS <= 30_000);
});

test('UX18 AC21 내 길이 프로젝트를 물으면 시연 저장소를 고르고, 채점 결과는 읽을 시간을 둔다', () => {
  assert.match(SRC, /data-action=choose-project\]'\)\.filter\(\{ hasText: repo \}\)/);
  assert.match(SRC, /data-section=continue-card/);
  const interview = SRC.slice(SRC.indexOf('async function interview'), SRC.indexOf('async function finish'));
  assert.match(interview, /scrollIntoViewIfNeeded\(\);\s+await h\.dwell\(4_000\)/);
  assert.equal(interview.match(/h\.optional\(/g).length, 1);
  assert.ok(LOOP_PLAN[6].budgetSec >= 65);
});

test('UX18 AC21 발표자 차례의 PageDown은 장면을 넘기지 않고 차례만 끝낸다', async () => {
  const c = createControls();
  const turn = c.presenterTurn(5_000);
  c.next();
  assert.equal(await turn, 'done');
  assert.doesNotThrow(() => c.checkpoint());
  c.next(); // 차례가 아니면 원래대로 장면을 넘긴다
  assert.throws(() => c.checkpoint(), SceneSkipped);
  assert.equal(await c.presenterTurn(150), 'timeout');
});
