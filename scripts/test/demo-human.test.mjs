// DM-1 자동 시연 (docs/specs/DM-1-auto-demo.md) — 브라우저 없이 확인할 수 있는 부분
import assert from 'node:assert/strict';
import { mkdtempSync, readFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { test } from 'node:test';
import { ROOT } from '../lib/common.mjs';
import { parseDemoArgs } from '../lib/demo/args.mjs';
import { DemoStopped, SceneSkipped, createAdvanceGate, createControls } from '../lib/demo/gate.mjs';
import { createHuman, moveSteps, typingDelays } from '../lib/demo/human.mjs';
import { HUMAN_PLAN, TOTAL_RANGE_SEC, TOTAL_TARGET_SEC, humanScenes, timingSummary } from '../lib/demo/plan.mjs';
import { runScenes } from '../lib/demo/runner.mjs';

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
  const gotos = src.match(/(?:page|h)\.goto\(/g) || [];
  // 장면 1 첫 화면 1번 + 목록에 사전 분석 링크가 없을 때의 예비 1번
  assert.ok(gotos.length <= 2, `plan.mjs goto ${gotos.length}번`);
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
  // 동작 시간(머무는 시간을 뺀 것)이 있으면 함께 적는다: 장면 예산을 정할 때 본다
  assert.match(timingSummary([{ no: 7, name: '면접', budgetSec: 65, sec: 65, bodySec: 52.3, skipped: false }]).text, /7 면접 65s \/ 예산 65s \(동작 52\.3s\)/);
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

// ── Codex #620 지적 6건 ──

/**
 * 가짜 화면: 선택자·이름을 한 줄 열쇠로 바꿔 누른 순서(clicks)·연 주소(gotos)를 기록한다.
 * visible(key)·enabled(key)가 false인 것은 안 보이거나 꺼져 있다. onClick(key)로 주소를 바꾼다
 */
function fakeApp({ url = 'about:blank', visible = () => true, enabled = () => true, onClick = () => {}, projectId = 7 } = {}) {
  const app = { url, clicks: [], gotos: [], typed: [], selected: [], count: () => 1 };
  const loc = (key) => ({
    key,
    first: () => loc(key),
    filter: () => loc(key),
    locator: (sel) => loc(`${key} ${sel}`),
    getByRole: (role, o = {}) => loc(`${key} ${role}:${o.name}`),
    waitFor: async () => {},
    scrollIntoViewIfNeeded: async () => {},
    boundingBox: async () => ({ x: 10, y: 10, width: 10, height: 10 }),
    isVisible: async () => visible(key),
    isEnabled: async () => enabled(key),
    isDisabled: async () => !enabled(key),
    count: async () => (visible(key) ? 1 : 0),
    fill: async () => {},
    inputValue: async () => app.selectValue ?? '',
    pressSequentially: async (c) => app.typed.push(c),
    selectOption: async (v) => {
      app.selected.push([key, v]);
      app.url = `${app.url}?analysisId=${v}`;
    },
    click: async (o) => {
      if (o?.trial) return; // 누를 수 있는지만 본다
      if (!enabled(key)) throw new Error(`꺼진 버튼을 누름: ${key}`);
      app.clicks.push(key);
      await onClick(key, app);
    },
  });
  const matches = (want) => (want instanceof RegExp ? want.test(app.url) : want(new URL(app.url)));
  app.page = {
    mouse: { move: async () => {}, wheel: async () => {} },
    url: () => app.url,
    goto: async (u) => {
      app.gotos.push(u);
      app.url = u;
    },
    locator: (sel, o = {}) => loc(o.hasText ? `${sel}|${o.hasText}` : sel),
    getByRole: (role, o = {}) => (role === 'button' && o.name === '떠나기' ? { ...loc('떠나기'), first: () => ({ waitFor: () => new Promise(() => {}) }) } : loc(`${role}:${o.name ?? ''}`)),
    getByLabel: (l) => loc(`label:${l}`),
    waitForURL: async (want) => {
      if (!matches(want)) throw new Error(`주소가 바뀌지 않음: ${app.url}`);
    },
    waitForFunction: async () => {},
    waitForLoadState: async () => {},
    waitForResponse: async () => ({ json: async () => ({ project: projectId == null ? null : { id: projectId } }) }),
    request: { get: async () => assert.fail('인증 없는 page.request로 조회하면 안 된다') },
  };
  return app;
}

/** 메뉴·링크를 누르면 실제 앱처럼 주소가 바뀐다 */
const BASE = 'http://fe';
function routes(key, app) {
  const to = [
    [/link:로그인$/, '/login'],
    [/button:로그인$/, '/dashboard'],
    [/link:분석 요청$/, '/analyses/new'],
    [/button:분석 요청$/, '/analyses/99'],
    [/link:내 프로젝트$/, '/analyses'],
    [/analyses\/12"\]/, '/analyses/12'],
    [/link:면접 준비$/, '/interview'],
    [/data-project-id="7"/, '/projects/7/interview'],
    [/link:팀$/, '/teams'],
    [/link:대시보드$/, '/dashboard'],
  ].find(([re]) => re.test(key));
  if (to) app.url = `${BASE}${to[1]}`;
}
function humanCtx(extra = {}) {
  const controls = createControls();
  return {
    base: BASE,
    log: () => {},
    controls,
    timing: [],
    cursorPos: { x: 0, y: 0 },
    sleep: async () => {},
    account: { email: 'a@b.c', password: 'pw' },
    url: 'https://github.com/o/r',
    fallback: 12,
    progressSec: 0.1,
    ...extra,
  };
}
const planScene = (no) => humanScenes(HUMAN_PLAN.filter((s) => s.no === no).map((s) => ({ ...s, budgetSec: 0 })))[0];

test('DM1 AC6 멈춘 동안은 장면 상한·예산 시간이 흐르지 않는다 (Codex #620)', async () => {
  const controls = createControls();
  const ctx = { log: () => {}, controls, timing: [], base: BASE, api: BASE };
  let sawPause = false;
  const [scene] = humanScenes([
    {
      no: 2,
      name: '멈춘 장면',
      budgetSec: 0,
      body: async (h) => {
        controls.togglePause();
        setTimeout(() => controls.togglePause(), 400);
        await h.dwell(20);
        await h.optional('멈춤 뒤 단계', async () => (sawPause = true));
      },
    },
  ]);
  const page = { on: () => {}, screenshot: async () => {} };
  const ok = await runScenes({ page, scenes: [{ ...scene, timeoutMs: 250 }], ctx, allow: [], outDir: mkdtempSync(join(tmpdir(), 'dm1-')), log: () => {}, stopOnTimeout: false });
  assert.equal(ok, true, '멈춘 400ms가 상한 250ms에 들어가면 안 된다');
  assert.equal(sawPause, true);
  assert.ok(ctx.timing[0].sec < 0.25, `장면 시간 ${ctx.timing[0].sec}s에 멈춘 시간이 들어감`);
  assert.ok(controls.pausedMs >= 350, `pausedMs ${controls.pausedMs}`);
});

test('DM1 AC6 멈추지 않은 장면은 상한을 넘으면 그대로 실패한다', async () => {
  const ctx = { log: () => {}, controls: createControls(), timing: [], base: BASE, api: BASE };
  const page = { on: () => {}, screenshot: async () => {} };
  const scenes = [{ no: 1, name: '느린 장면', timeoutMs: 100, run: () => new Promise((r) => setTimeout(r, 400)) }];
  assert.equal(await runScenes({ page, scenes, ctx, allow: [], outDir: mkdtempSync(join(tmpdir(), 'dm1-')), log: () => {}, stopOnTimeout: false }), false);
});

test('DM1 장면 5는 사전 분석의 프로젝트를 열고 기준 분석을 사전 분석으로 고른다 (Codex #620)', async () => {
  const app = fakeApp({ url: `${BASE}/dashboard`, onClick: routes });
  app.selectValue = '30'; // 최신 DONE은 다른 분석
  await planScene(5).run(app.page, humanCtx({ loggedIn: true, analysisId: 12 }));
  assert.ok(app.clicks.includes('a[data-project-id="7"]'), app.clicks.join('\n'));
  assert.deepEqual(app.selected, [['select[data-select=analysis]', '12']]);
});

test('DM1 장면 5는 프로젝트를 찾지 못하면 아무 프로젝트나 열지 않고 실패한다 (Codex #620)', async () => {
  const app = fakeApp({ url: `${BASE}/dashboard`, onClick: routes, projectId: null });
  await assert.rejects(planScene(5).run(app.page, humanCtx({ loggedIn: true, analysisId: 12 })), /프로젝트를 찾지 못/);
  assert.ok(!app.clicks.some((c) => c.includes('data-project-id')));
});

test('DM1 AC6 장면 2를 진행 화면에서 넘겨도 장면 3은 현장 분석이 아니라 사전 분석을 연다 (Codex #620)', async () => {
  const app = fakeApp({
    url: `${BASE}/`,
    onClick: (key, a) => {
      routes(key, a);
      if (/button:분석 요청$/.test(key)) ctx.controls.requestSkip(); // 진행 화면에서 PageDown
    },
  });
  const ctx = humanCtx();
  await planScene(2).run(app.page, ctx);
  assert.equal(ctx.timing[0].skipped, true);
  assert.equal(app.url, `${BASE}/analyses/99`);
  await planScene(3).run(app.page, ctx);
  assert.ok(app.clicks.includes('a[href$="/analyses/12"]'), app.clicks.join('\n'));
});

test('DM1 AC6 화면을 기다리는 중에 넘겨도 바로 이 장면만 끝나고 뒤에 남은 동작은 하지 않는다 (Codex #620)', async () => {
  const controls = createControls();
  const ctx = { log: () => {}, controls, timing: [], sleep: async () => {} };
  let arrive;
  const slow = new Promise((r) => (arrive = r)); // 자소서 확인이 늦어지는 화면
  let acted = 0;
  const [waiting, next] = humanScenes([
    {
      no: 5,
      name: '기다리는 장면',
      budgetSec: 0,
      body: async (h) => {
        setTimeout(() => controls.next(null), 50);
        await slow;
        await h.checkpoint(); // 모든 사람 동작의 첫 줄
        acted++;
      },
    },
    { no: 6, name: '다음 장면', budgetSec: 0, body: async (h) => (await h.dwell(100), acted++) },
  ]);
  const ended = await Promise.race([waiting.run(fakePage(), ctx).then(() => 'ended'), new Promise((r) => setTimeout(() => r('stuck'), 1000))]);
  assert.equal(ended, 'ended', '화면이 올 때까지 넘김을 무시했다');
  await next.run(fakePage(), ctx);
  arrive();
  await new Promise((r) => setTimeout(r, 20));
  assert.deepEqual(ctx.timing.map((t) => t.skipped), [true, false]);
  assert.equal(acted, 1, '넘긴 장면의 남은 동작이 다음 장면 화면을 눌렀다');
});

test('DM1 AC6 누를 것을 기다리는 중에 넘기면 나중에 나타나도 누르지 않는다 (Codex #620)', async () => {
  const controls = createControls();
  const ctx = { log: () => {}, controls, timing: [], sleep: async () => {} };
  let show;
  const shown = new Promise((r) => (show = r));
  let clicks = 0;
  const button = { first: () => button, waitFor: () => shown, scrollIntoViewIfNeeded: async () => {}, boundingBox: async () => null, click: async (o) => o?.trial || clicks++ };
  const [scene] = humanScenes([{ no: 1, name: '늦은 버튼', budgetSec: 0, body: async (h) => h.click(button) }]);
  setTimeout(() => controls.next(null), 50);
  await scene.run(fakePage(), ctx);
  show();
  await new Promise((r) => setTimeout(r, 20));
  assert.equal(ctx.timing[0].skipped, true);
  assert.equal(clicks, 0);
});

/** 가려져 있거나 움직이는 버튼: ready()가 될 때까지 Playwright처럼 기다렸다가 누른다. timeout이 지나면 TimeoutError */
function slowButton(ready, onClick) {
  const button = {
    first: () => button,
    waitFor: async () => {},
    scrollIntoViewIfNeeded: async () => {},
    boundingBox: async () => null,
    click: async ({ trial = false, timeout = 30_000 } = {}) => {
      const until = Date.now() + timeout;
      while (!ready()) {
        if (Date.now() > until) throw Object.assign(new Error('Timeout'), { name: 'TimeoutError' });
        await new Promise((r) => setTimeout(r, 5));
      }
      if (!trial) await onClick();
    },
  };
  return button;
}

test('DM1 AC6 가려진 버튼을 누르려고 기다리는 중에 넘기면 다음 장면에서 눌리지 않는다 (Codex #620)', async () => {
  const controls = createControls();
  const ctx = { log: () => {}, controls, timing: [], sleep: (ms) => new Promise((r) => setTimeout(r, Math.min(ms, 5))) };
  let ready = false;
  let clicks = 0;
  const button = slowButton(() => ready, () => clicks++);
  const [scene] = humanScenes([{ no: 1, name: '가려진 버튼', budgetSec: 0, body: async (h) => h.click(button) }]);
  setTimeout(() => controls.next(null), 50);
  const t0 = Date.now();
  await scene.run(fakePage(), ctx);
  assert.ok(Date.now() - t0 < 900, `넘김까지 ${Date.now() - t0}ms`);
  ready = true;
  await new Promise((r) => setTimeout(r, 60));
  assert.equal(ctx.timing[0].skipped, true);
  assert.equal(clicks, 0);
});

test('DM1 AC6 이미 시작한 누르기·주소 이동은 끝난 뒤에 넘긴다 (Codex #620)', async () => {
  for (const kind of ['click', 'goto']) {
    const controls = createControls();
    const ctx = { log: () => {}, controls, timing: [], sleep: async () => {} };
    const order = [];
    const slow = async () => {
      order.push('시작');
      controls.next(null);
      await new Promise((r) => setTimeout(r, 250));
      order.push('끝');
    };
    const page = { ...fakePage(), goto: slow, waitForLoadState: async () => {} };
    const [scene] = humanScenes([{ no: 1, name: kind, budgetSec: 0, body: async (h) => (kind === 'click' ? h.click(slowButton(() => true, slow)) : h.goto('http://fe/')) }]);
    await scene.run(page, ctx);
    order.push('다음 장면');
    assert.deepEqual(order, ['시작', '끝', '다음 장면'], kind);
    assert.equal(ctx.timing[0].skipped, true);
  }
});

test('DM1 AC6 화면을 기다리는 중에 Esc를 누르면 바로 시연이 멈춘다', async () => {
  const controls = createControls();
  const ctx = { log: () => {}, controls, timing: [], sleep: async () => {} };
  const [scene] = humanScenes([{ no: 1, name: '기다림', budgetSec: 0, body: () => new Promise((r) => setTimeout(r, 1000)) }]);
  setTimeout(() => controls.stop(), 50);
  await assert.rejects(scene.run(fakePage(), ctx), DemoStopped);
});

test('DM1 장면 3은 이미 배운 흐름이 다른 단계로 열려도 읽기 단계를 골라 따라 읽는다 (Codex #620)', async () => {
  let stage = 'check'; // 리허설로 읽음이 남으면 nextStage가 확인이다
  const app = fakeApp({
    url: `${BASE}/analyses/12`,
    visible: (key) => !/flow-read|read-next/.test(key) || stage === 'read',
    onClick: (key, a) => {
      if (/data-flow-stage=read/.test(key)) stage = 'read';
      routes(key, a);
    },
  });
  await planScene(3).run(app.page, humanCtx({ loggedIn: true, analysisId: 12 }));
  const at = (re) => app.clicks.findIndex((c) => re.test(c));
  assert.ok(at(/data-flow-stage=read/) >= 0, app.clicks.join('\n'));
  assert.ok(at(/data-flow-stage=read/) < at(/read-next/), app.clicks.join('\n'));

  const fresh = fakeApp({ url: `${BASE}/analyses/12`, onClick: routes });
  await planScene(3).run(fresh.page, humanCtx({ loggedIn: true, analysisId: 12 }));
  assert.ok(!fresh.clicks.some((c) => /data-flow-stage/.test(c)), '이미 읽기 단계면 누르지 않는다');
});

test('DM1 AC6 로그인 도중에 장면 2를 넘기면 다음 장면이 로그인부터 한다 (Codex #620)', async () => {
  const app = fakeApp({ url: `${BASE}/`, onClick: routes });
  const ctx = humanCtx();
  ctx.controls.requestSkip();
  await planScene(2).run(app.page, ctx);
  assert.equal(ctx.timing[0].skipped, true);
  await planScene(6).run(app.page, ctx);
  assert.ok(app.clicks.indexOf('button:로그인') >= 0 && app.clicks.indexOf('button:로그인') < app.clicks.findIndex((c) => /link:팀$/.test(c)), app.clicks.join('\n'));
});

test('DM1 장면 2만 돌리면 첫 화면을 먼저 연다 (Codex #620)', async () => {
  const app = fakeApp({ onClick: routes });
  await planScene(2).run(app.page, humanCtx());
  assert.equal(app.gotos[0], `${BASE}/`);
  const second = fakeApp({ url: `${BASE}/`, onClick: routes });
  await planScene(2).run(second.page, humanCtx());
  assert.deepEqual(second.gotos, [], '전체 실행에서는 장면 1이 연 화면을 쓴다');
});

test('DM1 장면 3 흐름 재생은 마지막 단계에서 다음 버튼을 누르지 않는다 (Codex #620)', async () => {
  const app = fakeApp({ url: `${BASE}/analyses/12`, onClick: routes, enabled: (key) => !/다음 단계/.test(key) });
  await planScene(3).run(app.page, humanCtx({ loggedIn: true, analysisId: 12 }));
  assert.ok(app.clicks.some((c) => /흐름 재생 열기/.test(c)));
  assert.ok(!app.clicks.some((c) => /다음 단계/.test(c)));
});

// ── 흐름이 있는 분석(발표 조건)으로 돌려 찾은 두 가지 (12-22 QA-1) ──

test('DM1 장면 3은 만들어 둔 실행 흐름이 없으면 코드 지도를 보이고 넘어간다', async () => {
  const app = fakeApp({ url: `${BASE}/analyses/12`, onClick: routes, visible: (key) => !/흐름 재생 열기/.test(key) });
  const waited = [];
  const locator = app.page.locator;
  app.page.locator = (sel, o) => {
    const l = locator(sel, o);
    return { ...l, first: () => ({ ...l.first(), waitFor: async () => waited.push(sel) }) };
  };
  await planScene(3).run(app.page, humanCtx({ loggedIn: true, analysisId: 12 }));
  assert.ok(waited.some((s) => s.includes('[data-status=DONE]') && s.includes('[data-message=flows-empty]')), waited.join('\n'));
  assert.equal(app.clicks.at(-1), '[data-tab=structure]');
});

test('DM1 장면 4는 코드 줄을 보고 배우기 방으로 돌아와 퀴즈 탭을 누른다', async () => {
  let room = 'OVERVIEW';
  const app = fakeApp({
    url: `${BASE}/analyses/12`,
    onClick: (key, a) => {
      routes(key, a);
      const r = key.match(/data-room=(\w+)/)?.[1];
      if (r) room = r;
      if (key === '[data-e2e=concept-lines]') room = 'MAP'; // 코드 줄은 지도 방 파일 탭에서 열린다
      if (key === '[data-tab=quiz]') assert.equal(room, 'LEARN', '퀴즈 탭은 배우기 방에만 있다');
    },
  });
  await planScene(4).run(app.page, humanCtx({ loggedIn: true, analysisId: 12 }));
  assert.ok(app.clicks.includes('[data-tab=quiz]'));
});

test('DM1 AC5 머무름은 쉰 횟수가 아니라 실제 시계로 센다 (Windows 타이머는 100ms가 더 길다)', async () => {
  const h = createHuman(fakePage(), { controls: createControls(), ctx: { log: () => {} }, sleep: (ms) => new Promise((r) => setTimeout(r, ms * 1.5)) });
  const t = Date.now();
  await h.dwell(600);
  const took = Date.now() - t;
  assert.ok(took >= 590 && took < 780, `600ms 머무름이 ${took}ms`); // 횟수로 세면 900ms
});

test('DM1 AC5 앞 장면이 예산을 넘기면 다음 장면이 남는 시간에서 만회한다 (한 장면에 5초까지)', async () => {
  const run = async (lagMs) => {
    const slept = [];
    const ctx = { log: () => {}, controls: createControls(), timing: [], sleep: async (ms) => slept.push(ms), lagMs };
    const [scene] = humanScenes([{ no: 2, name: '여유 있는 장면', budgetSec: 10, body: async () => {} }]);
    await scene.run(fakePage(), ctx);
    return slept.reduce((a, b) => a + b, 0);
  };
  const near = (got, want) => assert.ok(Math.abs(got - want) <= 150, `머무름 ${got}ms, 기대 ${want}ms`);
  near(await run(0), 10_000);
  near(await run(3_000), 7_000);
  near(await run(20_000), 5_000);
});

test('UX18 AC21 스크롤하는 순간 요소가 다시 그려지면 새 요소를 찾아 누르고, 다른 오류는 그대로 던진다', async () => {
  const make = (message, times) => {
    const seen = { scroll: 0, clicks: 0 };
    const target = {
      first: () => target,
      waitFor: async () => {},
      scrollIntoViewIfNeeded: async () => { if (seen.scroll++ < times) throw new Error(message); },
      boundingBox: async () => ({ x: 0, y: 0, width: 10, height: 10 }),
      click: async (o) => { if (!o?.trial) seen.clicks++; },
    };
    return { target, seen };
  };
  const h = createHuman(fakePage(), { controls: createControls(), ctx: { log: () => {} }, sleep: async () => {} });
  const redrawn = make('locator.scrollIntoViewIfNeeded: Element is not attached to the DOM', 2);
  await h.click(redrawn.target);
  assert.deepEqual(redrawn.seen, { scroll: 3, clicks: 1 });
  const broken = make('Target page has been closed', 1);
  await assert.rejects(h.click(broken.target), /has been closed/);
  assert.equal(broken.seen.clicks, 0);
});
