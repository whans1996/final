// 자동 시연 (DM-1, docs/specs/DM-1-auto-demo.md): 사람이 쓰는 것처럼 보이는 동작.
// 커서 점이 대상까지 움직여 누르고, 글자를 한 자씩 찍고, 화면은 메뉴·링크·탭을 눌러 옮긴다.
// 장면 파일(scenes.mjs)의 "고정 시간 기다림 금지"(V-3 AC5)는 검사 장면 규칙이다. 시연의 머무름(dwell)은
// 청중이 읽을 시간이라 이 파일과 plan.mjs에서만 쓴다.

import { DemoStopped, SceneSkipped, activeNow } from './gate.mjs';

/** 브라우저에 주입하는 커서 점. Playwright 마우스는 OS 커서를 움직이지 않아 화면에 보이는 점을 따로 그린다 */
export function cursorInit() {
  const make = () => {
    if (document.getElementById('__demo-cursor')) return;
    const dot = document.createElement('div');
    dot.id = '__demo-cursor';
    dot.setAttribute('aria-hidden', 'true');
    Object.assign(dot.style, {
      position: 'fixed',
      left: '0px',
      top: '0px',
      width: '22px',
      height: '22px',
      margin: '-11px 0 0 -11px',
      borderRadius: '50%',
      background: 'rgba(20, 20, 20, 0.35)',
      border: '2px solid rgba(255, 255, 255, 0.95)',
      boxShadow: '0 1px 6px rgba(0, 0, 0, 0.45)',
      pointerEvents: 'none',
      zIndex: '2147483647',
      transition: 'transform 90ms ease-out',
      transform: 'translate(-100px, -100px)',
    });
    document.documentElement.appendChild(dot);
    let x = -100;
    let y = -100;
    let scale = 1;
    const draw = () => {
      dot.style.transform = `translate(${x}px, ${y}px) scale(${scale})`;
    };
    addEventListener('mousemove', (e) => ((x = e.clientX), (y = e.clientY), draw()), true);
    addEventListener('mousedown', () => ((scale = 0.7), draw()), true);
    addEventListener('mouseup', () => ((scale = 1), draw()), true);
  };
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', make);
  else make();
}

/** 글자마다 누르는 간격 (AC3: 40~110ms). rand는 테스트가 고정한다 */
export function typingDelays(text, rand = Math.random) {
  return [...text].map(() => 40 + Math.floor(rand() * 71));
}

/** 커서가 from → to로 움직일 때 나눌 걸음 수 (멀수록 많이, 6~35) */
export function moveSteps(from, to) {
  const dist = Math.hypot(to.x - from.x, to.y - from.y);
  return Math.max(6, Math.min(35, Math.round(dist / 22)));
}

const realSleep = (ms) => new Promise((r) => setTimeout(r, ms));

/** 누를 수 있는지 한 번에 확인하는 시간, 모두 합친 상한 */
const ACT_SLICE_MS = 300;
const ACT_WAIT_MS = 30_000;
/** 시작한 동작 하나의 상한: 넘김은 길어야 이만큼 늦는다 */
const ACT_LIMIT_MS = 3_000;
const GOTO_LIMIT_MS = 10_000;

/**
 * 장면 하나에서 쓰는 사람 동작 묶음.
 * @param {import('playwright').Page} page
 * @param {object} o
 * @param {{ checkpoint: () => void, paused: boolean, pausedMs: number }} o.controls 멈춤·넘김·중지 (gate.mjs createControls)
 * @param {object} o.ctx base·log·secret(비밀번호, 오류에 남기지 않는다)
 * @param {{ x: number, y: number }} [o.pos] 마지막 커서 위치 (장면 사이에 이어 간다)
 */
export function createHuman(page, { controls, ctx, pos = { x: 200, y: 200 }, rand = Math.random, sleep = realSleep }) {
  const log = ctx.log || (() => {});

  /** 멈춤이면 풀릴 때까지 기다리고, 넘김·중지면 던진다 */
  async function checkpoint() {
    controls.checkpoint();
    while (controls.paused) {
      await sleep(100);
      controls.checkpoint();
    }
  }

  /** 화면을 바꾸는 동작 하나: 직전에 넘김을 확인하고, 시작했으면 끝날 때까지 장면을 넘기지 않는다 (Codex #620) */
  async function act(run) {
    await checkpoint();
    return controls.act ? controls.act(run) : run();
  }

  /**
   * 누를 수 있을 때까지(가림·움직임·꺼짐) 짧게 끊어 확인만 되풀이한다. 실제로 누르는 동작이 오래 걸려 있으면
   * 넘긴 뒤에 눌릴 수 있어, 기다림은 누르지 않는 확인(trial)으로 한다
   */
  async function clickable(target) {
    const until = activeNow(controls) + ACT_WAIT_MS;
    for (;;) {
      await checkpoint();
      try {
        return await target.click({ trial: true, timeout: ACT_SLICE_MS });
      } catch (e) {
        if (e?.name !== 'TimeoutError' || activeNow(controls) > until) throw e;
      }
    }
  }

  async function moveTo(x, y) {
    await act(() => page.mouse.move(x, y, { steps: moveSteps(pos, { x, y }) }));
    pos.x = x;
    pos.y = y;
  }

  /** 청중이 읽을 시간. 멈춤 동안은 시간이 흐르지 않는다 */
  async function dwell(ms) {
    let left = ms;
    while (left > 0) {
      await checkpoint();
      const step = Math.min(100, left);
      const before = activeNow(controls);
      await sleep(step);
      left -= Math.max(step, activeNow(controls) - before); // Windows 타이머는 100ms가 109ms쯤이라 횟수로 세면 4분에 10초 넘게 밀린다
    }
  }

  /**
   * 대상을 화면 안으로 올린다. 그 순간 화면이 다시 그려져 요소가 바뀌면 Playwright가 기다리지 않고
   * 바로 오류를 내므로, 새로 그려진 요소를 다시 찾는다 (12-24 장면 5에서 실제로 남)
   */
  async function reveal(locator) {
    const target = locator.first();
    const until = activeNow(controls) + ACT_WAIT_MS;
    for (;;) {
      await checkpoint();
      try {
        return await target.scrollIntoViewIfNeeded();
      } catch (e) {
        if (!/not attached to the DOM/.test(e?.message ?? '') || activeNow(controls) > until) throw e;
        await sleep(100);
        await target.waitFor();
      }
    }
  }

  /** 대상을 화면 안으로 올리고 커서를 가운데로 옮긴다 */
  async function aim(target) {
    await reveal(target);
    const box = await target.boundingBox();
    if (box) await moveTo(box.x + box.width / 2, box.y + box.height / 2);
  }

  /** 커서를 대상 가운데로 옮긴 뒤 누른다 */
  async function click(locator, { pause = 180 } = {}) {
    await checkpoint();
    const target = locator.first();
    await target.waitFor();
    await aim(target);
    await sleep(pause);
    await clickable(target);
    await act(() => target.click({ timeout: ACT_LIMIT_MS })); // 기다리는 사이 넘겼으면 누르지 않는다
  }

  /** 입력란을 눌러 비우고 한 자씩 찍는다. secret이면 오류 메시지에 값을 남기지 않는다 */
  async function type(locator, text, { secret = false } = {}) {
    await click(locator);
    const target = locator.first();
    await act(() => target.fill('', { timeout: ACT_LIMIT_MS }));
    const delays = typingDelays(text, rand);
    try {
      for (let i = 0; i < text.length; i++) {
        await act(() => target.pressSequentially([...text][i], { timeout: ACT_LIMIT_MS }));
        await sleep(delays[i]);
      }
    } catch (e) {
      if (!secret || e instanceof DemoStopped || e instanceof SceneSkipped) throw e;
      throw new Error('비밀 입력란에 입력하지 못했습니다 (값은 기록하지 않음)');
    }
  }

  /** 고르기 상자로 커서를 옮겨 값을 고른다. 이미 그 값이면 그대로 둔다 (펼친 목록은 OS 창이라 누르지 않는다) */
  async function select(locator, value) {
    await checkpoint();
    const target = locator.first();
    await target.waitFor();
    if ((await target.inputValue()) === value) return;
    await aim(target);
    await sleep(180);
    await act(() => target.selectOption(value, { timeout: ACT_LIMIT_MS }));
  }

  /** 긴 글 붙여 넣기 */
  async function paste(locator, text) {
    await click(locator);
    await act(() => locator.first().fill(text, { timeout: ACT_LIMIT_MS }));
  }

  /** 주소로 이동. 새 화면이 시작되는 데까지만 붙잡고, 다 뜨기를 기다리는 동안에는 넘길 수 있다 */
  async function goto(url) {
    await act(() => page.goto(url, { waitUntil: 'commit', timeout: GOTO_LIMIT_MS }));
    await page.waitForLoadState();
  }

  /** 마우스 휠로 천천히 내린다 (음수면 올린다) */
  async function scroll(total = 600, { stepPx = 120, gap = 160 } = {}) {
    for (let done = 0; done < Math.abs(total); done += stepPx) {
      await act(() => page.mouse.wheel(0, Math.sign(total) * stepPx));
      await sleep(gap);
    }
  }

  /**
   * 메뉴 이름으로 이동한다 (AC3). 메뉴에 그 이름이 없으면(새 UI에서 이름이 바뀜) 주소로 가고 경고를 남긴다:
   * 시연은 멈추지 않고, 기록을 보고 장면 계획의 이름을 고친다
   */
  async function nav(label, path) {
    await checkpoint();
    // 모바일 서랍 메뉴처럼 숨은 메뉴의 같은 이름 링크는 빼고 보이는 것만
    const link = page.getByRole('navigation').getByRole('link', { name: label, exact: true }).filter({ visible: true });
    if (await link.first().isVisible().catch(() => false)) {
      await click(link);
    } else {
      log(`     ⚠️ 메뉴 "${label}"이 보이지 않아 주소 ${path}로 이동 (장면 계획의 메뉴 이름 확인)`);
      ctx.navFallbacks = (ctx.navFallbacks || 0) + 1;
      await goto(`${ctx.base}${path}`);
    }
    if (!path) return;
    const arrived = (url) => url.pathname.startsWith(path.split('?')[0]);
    // 풀던 퀴즈처럼 떠날 때 묻는 화면이면 사람처럼 "떠나기"를 누른다
    const leave = page.getByRole('button', { name: '떠나기', exact: true });
    const which = await Promise.race([
      page.waitForURL(arrived).then(() => 'moved', () => 'timeout'),
      leave.first().waitFor().then(() => 'asked', () => 'timeout'),
    ]);
    if (which === 'asked') {
      await click(leave);
      await page.waitForURL(arrived);
    } else if (which === 'timeout') await page.waitForURL(arrived);
  }

  /** 시간이 남을 때만 하는 단계 (AC5): 장면 예산을 15초 넘기면 건너뛴다 */
  async function optional(name, fn) {
    if (ctx.sceneDeadline && activeNow(controls) > ctx.sceneDeadline) {
      log(`     ⏩ 시간이 넘어 "${name}" 생략`);
      return;
    }
    await fn();
  }

  /** 발표자가 말하는 차례. PageDown을 누르거나 ms가 지나면 이어 간다 */
  const presenterTurn = (ms) => controls.presenterTurn(ms);

  return { checkpoint, dwell, presenterTurn, click, reveal, type, paste, select, scroll, goto, nav, optional, moveTo, pos };
}
