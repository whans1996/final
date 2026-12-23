// 시연 장면 넘김 (WP-14 AC5). 발표자가 PageDown(브라우저)이나 Enter(터미널)를 누르면 다음 장면을 시작한다.
// 기다리는 동안이 아닐 때 들어온 신호는 버린다: 장면 도중 잘못 누른 PageDown이 다음 쉼을 건너뛰지 않게.

/** close(): 브라우저가 닫히면 지금 기다림을 풀고 이후 기다림도 바로 끝낸다 (누를 곳이 없어 멈추지 않게) */
/** @returns {{ readonly waiting: boolean, wait: () => Promise<void>, signal: () => void, close: () => void }} */
export function createAdvanceGate({ auto = false } = {}) {
  let resolve = null;
  let closed = false;
  return {
    get waiting() {
      return resolve != null;
    },
    wait() {
      if (auto || closed) return Promise.resolve();
      return new Promise((r) => {
        resolve = r;
      });
    },
    signal() {
      if (!resolve) return;
      const r = resolve;
      resolve = null;
      r();
    },
    close() {
      closed = true;
      this.signal();
    },
  };
}

/** 브라우저 PageDown을 gate 신호로 잇는다 (모든 페이지, 새로 고침 뒤에도). 기본 스크롤은 막는다 */
export async function bindPageDown(context, gate) {
  await context.exposeBinding('__demoAdvance', () => gate.signal());
  await context.addInitScript(() => {
    window.addEventListener(
      'keydown',
      (e) => {
        if (e.key !== 'PageDown') return;
        e.preventDefault();
        e.stopPropagation();
        window.__demoAdvance?.();
      },
      true,
    );
  });
}

/** 터미널 Enter를 gate 신호로 잇는다 (리모컨이 안 될 때). 닫는 함수를 돌려준다 */
export function bindEnter(gate, input = process.stdin) {
  if (!input.isTTY) return () => {};
  const onData = (buf) => {
    if (/[\r\n]/.test(String(buf))) gate.signal();
  };
  input.setEncoding?.('utf8');
  input.on('data', onData);
  input.resume();
  return () => {
    input.off('data', onData);
    input.pause();
  };
}

// ── 자동 시연 발표자 제어 (DM-1 AC6, docs/specs/DM-1-auto-demo.md) ──
// PageUp 멈춤·다시 (Space는 스크립트가 글자를 찍을 때도 눌려 쓰지 않는다), PageDown 지금 장면 끝내기, Esc 시연 멈춤

/** Esc: 시연을 멈추고 브라우저는 그대로 둔다 (그 뒤 사람이 직접 조작) */
export class DemoStopped extends Error {
  constructor() {
    super('발표자가 시연을 멈췄습니다 (Esc)');
  }
}

/** PageDown: 지금 장면을 끝내고 다음 장면으로 */
export class SceneSkipped extends Error {
  constructor() {
    super('발표자가 다음 장면으로 넘겼습니다 (PageDown)');
  }
}

/**
 * 멈춘 시간을 뺀 지금 시각(ms). 장면 상한·예산·생략 판단이 모두 이 시계를 쓴다: 멈춘 동안은 흐르지 않는다 (Codex #620)
 * @param {{ pausedMs: number }|null|undefined} controls 자동 시연이 아니면 없다 (보통 시계)
 */
export const activeNow = (controls) => Date.now() - (controls?.pausedMs ?? 0);

/**
 * 장면 본문을 돌리면서 넘김·중지를 지켜본다. 본문이 화면을 기다리는 중(waitFor 등)이어도 바로 던진다 (Codex #620).
 * Playwright 기다림은 취소할 수 없어 본문은 뒤에 남는다 → 본문에는 끝난 뒤 늘 던지는 scoped를 주어, 늦게 깨어나도 다음 장면 화면을 누르지 않게 한다
 * 화면을 바꾸는 동작(누르기·입력·이동)은 scoped.act로 부른다: 넘기는 순간 진행 중이면 그것이 끝난 뒤에 넘겨, 앞 장면의 누르기가 다음 장면에서 실행되지 않는다
 * @param {(scoped: { checkpoint: () => void, act: <T>(run: () => Promise<T>) => Promise<T>, paused: boolean, pausedMs: number }) => Promise<void>} body
 */
export async function runInterruptible(controls, body) {
  let ended = false;
  let acting = null;
  const scoped = {
    get paused() {
      return !ended && controls.paused;
    },
    get pausedMs() {
      return controls.pausedMs;
    },
    presenterTurn: (ms) => (ended ? Promise.reject(new SceneSkipped()) : controls.presenterTurn(ms)),
    checkpoint() {
      if (ended) throw new SceneSkipped();
      controls.checkpoint();
    },
    act(run) {
      if (ended) throw new SceneSkipped();
      const doing = run();
      acting = doing;
      return doing;
    },
  };
  let timer;
  const interrupted = new Promise((_, reject) => {
    timer = setInterval(() => {
      try {
        controls.checkpoint();
      } catch (e) {
        reject(e);
      }
    }, 100);
  });
  const running = Promise.resolve().then(() => body(scoped));
  running.catch(() => {}); // 넘긴 뒤 남은 본문의 실패는 장면 결과가 아니다
  try {
    await Promise.race([running, interrupted]);
  } finally {
    ended = true;
    clearInterval(timer);
    await Promise.resolve(acting).catch(() => {});
  }
}

export function createControls() {
  let paused = false;
  let pausedAt = 0;
  let pausedTotal = 0;
  let stopped = false;
  let skip = false;
  let turn = null; // 발표자 차례를 끝내는 함수 (기다리는 중일 때만)
  return {
    get paused() {
      return paused;
    },
    /** 지금까지 멈춰 있던 시간 합계 (멈춘 중이면 지금까지) */
    get pausedMs() {
      return pausedTotal + (paused ? Date.now() - pausedAt : 0);
    },
    get stopped() {
      return stopped;
    },
    togglePause() {
      if (paused) pausedTotal += Date.now() - pausedAt;
      else pausedAt = Date.now();
      paused = !paused;
      return paused;
    },
    requestSkip() {
      skip = true;
    },
    /**
     * 발표자 차례 (UX-18 장면 7: 답을 말로). PageDown이면 'done', ms가 지나면 'timeout'. 멈춘 동안은 시간이 흐르지 않는다.
     * 이 동안의 PageDown은 장면을 넘기지 않고 차례만 끝낸다
     */
    presenterTurn(ms) {
      return new Promise((resolve) => {
        const until = activeNow(this) + ms;
        const finish = (how) => {
          clearInterval(timer);
          turn = null;
          resolve(how);
        };
        const timer = setInterval(() => (stopped || activeNow(this) >= until) && finish('timeout'), 100);
        turn = () => finish('done');
      });
    },
    /** PageDown: 발표자 차례면 그것을 끝내고, 장면 사이 기다림이 있으면 그것을 풀고, 아니면 지금 장면을 넘긴다 */
    next(gate) {
      if (turn) return turn();
      if (gate?.waiting) gate.signal();
      else skip = true;
    },
    stop() {
      stopped = true;
      if (paused) this.togglePause();
    },
    /** 사람 동작마다 부른다: 중지면 DemoStopped, 넘김이면 SceneSkipped (넘김은 한 번만) */
    checkpoint() {
      if (stopped) throw new DemoStopped();
      if (skip) {
        skip = false;
        throw new SceneSkipped();
      }
    },
  };
}

/** 브라우저 키(PageDown·PageUp·Esc)를 제어에 잇는다 (모든 페이지, 새로 고침 뒤에도) */
export async function bindControls(context, gate, controls, log = console.log) {
  await context.exposeBinding('__demoControl', (_src, action) => {
    if (action === 'next') controls.next(gate);
    else if (action === 'pause') log(controls.togglePause() ? '⏸ 멈춤 (PageUp으로 다시)' : '▶ 다시');
    else if (action === 'stop') {
      controls.stop();
      gate.close();
    }
  });
  await context.addInitScript(() => {
    window.addEventListener(
      'keydown',
      (e) => {
        const action = { PageDown: 'next', PageUp: 'pause', Escape: 'stop' }[e.key];
        if (!action) return;
        e.preventDefault();
        e.stopPropagation();
        window.__demoControl?.(action);
      },
      true,
    );
  });
}
