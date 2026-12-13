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
