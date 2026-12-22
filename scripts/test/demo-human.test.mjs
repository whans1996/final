// DM-1 자동 시연 (docs/specs/DM-1-auto-demo.md) — 브라우저 없이 확인할 수 있는 부분
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { test } from 'node:test';
import { ROOT } from '../lib/common.mjs';
import { parseDemoArgs } from '../lib/demo/args.mjs';
import { DemoStopped, SceneSkipped, createAdvanceGate, createControls } from '../lib/demo/gate.mjs';
import { createHuman, moveSteps, typingDelays } from '../lib/demo/human.mjs';
import { HUMAN_PLAN, TOTAL_RANGE_SEC, TOTAL_TARGET_SEC, humanScenes, timingSummary } from '../lib/demo/plan.mjs';

const DEMO_OK = ['--demo', '--url', 'https://github.com/o/r', '--fallback', '12'];

test('DM1 AC1 --human 인자: 시연에서만, 진행 화면 기본 10초(--wait로 바꿈), 동작 늦춤 기본 0', () => {
  const o = parseDemoArgs([...DEMO_OK, '--auto', '--human']);
  assert.equal(o.error, null);
  assert.deepEqual([o.human, o.auto, o.progressSec, o.slowMo], [true, true, 10, 0]);
  const w = parseDemoArgs([...DEMO_OK, '--human', '--wait', '15', '--slow', '100']);
  assert.deepEqual([w.progressSec, w.slowMo], [15, 100]);
  assert.match(parseDemoArgs(['--ci', '--human']).error, /--human는 --demo/);
  const plain = parseDemoArgs(DEMO_OK);
  assert.deepEqual([plain.human, plain.slowMo], [false, 300]);
});

test('DM1 AC3 한 자씩 입력 간격은 40~110ms, 커서 걸음은 거리에 비례(6~35)', () => {
  assert.deepEqual(typingDelays('abc', () => 0), [40, 40, 40]);
  assert.deepEqual(typingDelays('가나', () => 0.999), [110, 110]);
  assert.equal(moveSteps({ x: 0, y: 0 }, { x: 1, y: 1 }), 6);
  assert.equal(moveSteps({ x: 0, y: 0 }, { x: 5000, y: 0 }), 35);
});

test('DM1 AC3 장면 계획은 주소 이동(goto)을 장면 1 첫 화면에만 쓰고 나머지는 메뉴·링크를 누른다', () => {
  const src = readFileSync(join(ROOT, 'scripts', 'lib', 'demo', 'plan.mjs'), 'utf8').replace(/\/\/.*$/gm, '');
  const gotos = src.match(/page\.goto\(/g) || [];
  // 장면 1 첫 화면 1번 + 목록에 사전 분석 링크가 없을 때의 예비 1번
  assert.ok(gotos.length <= 2, `plan.mjs page.goto ${gotos.length}번`);
});

test('DM1 AC4 참고 계획의 장면 예산 합계는 240초', () => {
  assert.equal(TOTAL_TARGET_SEC, 240);
  assert.equal(HUMAN_PLAN.reduce((a, s) => a + s.budgetSec, 0), TOTAL_TARGET_SEC);
  for (const s of HUMAN_PLAN) assert.ok(s.budgetSec > 0 && typeof s.body === 'function', `장면 ${s.no}`);
});

test('DM1 AC4 실제 시간 요약: 장면별·합계, 3분 45초~4분 15초 안인지', () => {
  const t = [
    { no: 1, name: '문제', budgetSec: 25, sec: 25.2, skipped: false },
    { no: 2, name: '분석 시작', budgetSec: 215, sec: 214, skipped: true },
  ];
  const s = timingSummary(t);
  assert.equal(s.total, 239.2);
  assert.equal(s.within, true);
  assert.match(s.text, /2 분석 시작 214s \/ 예산 215s \(넘김\)/);
  assert.match(s.text, /합계 3:59 \(목표 4:00, 범위 안\)/);
  assert.equal(timingSummary([{ no: 1, name: 'x', budgetSec: 1, sec: TOTAL_RANGE_SEC[1] + 1 }]).within, false);
});

/** 가짜 페이지: 마우스·대기만 기록 */
function fakePage() {
  const moves = [];
  return { moves, mouse: { move: async (x, y, o) => moves.push([x, y, o.steps]), wheel: async () => {} } };
}

test('DM1 AC5 장면이 예산보다 빨리 끝나면 남은 시간을 머물러 채우고, 실제 시간을 남긴다', async () => {
  const slept = [];
  const controls = createControls();
  const ctx = { log: () => {}, controls, timing: [], cursorPos: { x: 0, y: 0 }, sleep: async (ms) => slept.push(ms) };
  const [scene] = humanScenes([{ no: 1, name: '짧은 장면', budgetSec: 1, body: async () => {} }]);
  await scene.run(fakePage(), ctx);
  assert.equal(slept.reduce((a, b) => a + b, 0) >= 900, true, `머문 시간 ${slept.reduce((a, b) => a + b, 0)}ms`);
  assert.equal(ctx.timing[0].no, 1);
  assert.equal(ctx.timing[0].skipped, false);
});

test('DM1 AC5 예산을 15초 넘긴 뒤의 생략 가능 단계는 건너뛴다', async () => {
  const logs = [];
  const ctx = { log: (l) => logs.push(l), sceneDeadline: Date.now() - 1 };
  const h = createHuman(fakePage(), { controls: createControls(), ctx, sleep: async () => {} });
  let ran = false;
  await h.optional('퀴즈', async () => (ran = true));
  assert.equal(ran, false);
  assert.match(logs[0], /"퀴즈" 생략/);
});

test('DM1 AC6 발표자 제어: PageUp 멈춤·다시, PageDown은 장면 넘김(기다리는 중이면 기다림을 푼다), Esc는 중지', async () => {
  const c = createControls();
  assert.equal(c.togglePause(), true);
  assert.equal(c.paused, true);
  assert.equal(c.togglePause(), false);
  c.requestSkip();
  assert.throws(() => c.checkpoint(), SceneSkipped);
  assert.doesNotThrow(() => c.checkpoint()); // 넘김은 한 번만
  c.stop();
  assert.throws(() => c.checkpoint(), DemoStopped);
  assert.equal(c.stopped, true);

  // 멈춘 동안 머무름 시간은 흐르지 않는다: 멈춤을 풀어야 끝난다
  const p = createControls();
  p.togglePause();
  let ticks = 0;
  const h = createHuman(fakePage(), {
    controls: p,
    ctx: { log: () => {} },
    sleep: async () => {
      ticks++;
      if (ticks === 5) p.togglePause();
    },
  });
  await h.dwell(200);
  assert.ok(ticks >= 6, `ticks ${ticks}`);

  // 넘김 신호: 장면 사이 기다림이 있으면 그 기다림을 푼다
  const gate = createAdvanceGate();
  const c2 = createControls();
  const waited = gate.wait();
  c2.next(gate);
  await waited;
  assert.doesNotThrow(() => c2.checkpoint());
  c2.next(gate); // 기다리지 않을 때는 장면 넘김
  assert.throws(() => c2.checkpoint(), SceneSkipped);
});

test('DM1 AC6 넘김(PageDown)은 장면 실패가 아니다', async () => {
  const controls = createControls();
  controls.requestSkip();
  const ctx = { log: () => {}, controls, timing: [], sleep: async () => {} };
  const [scene] = humanScenes([{ no: 3, name: '넘길 장면', budgetSec: 5, body: async (h) => h.dwell(1000) }]);
  await scene.run(fakePage(), ctx);
  assert.equal(ctx.timing[0].skipped, true);
});

test('DM1 AC7 실행 아이콘 파일: 계정은 환경변수, 인자는 저장소 밖 파일, 없으면 알리고 멈춘다', () => {
  const src = readFileSync(join(ROOT, 'scripts', 'demo-launch.cmd'), 'utf8');
  assert.match(src, /\r\n/, 'cmd는 CRLF');
  assert.match(src, /if not defined DEMO_EMAIL goto noaccount/);
  assert.match(src, /if not defined DEMO_PASSWORD goto noaccount/);
  assert.match(src, /%USERPROFILE%\\\.vibenote\\demo\.args/);
  assert.match(src, /node scripts\\demo\.mjs --demo --auto --human %DEMO_ARGS%/);
  assert.doesNotMatch(src, /DEMO_PASSWORD=/);
});
