// 발표 자료에서 시연으로 넘어가기 (UX-18 7절). 순수 함수만 둔다 (scripts/present.mjs가 쓴다)

/** demo.args 한 줄을 인자 배열로. 따옴표로 묶은 값은 한 덩어리 */
export function splitArgs(line = '') {
  return [...String(line).trim().matchAll(/"([^"]*)"|(\S+)/g)].map((m) => m[1] ?? m[2]);
}

/**
 * 시연을 켤 준비가 됐는지. 빠진 것을 한국어로 돌려준다 (비밀번호 값은 넣지 않는다)
 * @returns {string[]}
 */
export function missingForDemo({ env = {}, argsLine = null }) {
  const out = [];
  if (!env.DEMO_EMAIL || !env.DEMO_PASSWORD) out.push('시연 계정(환경변수 DEMO_EMAIL·DEMO_PASSWORD)');
  const args = argsLine == null ? [] : splitArgs(argsLine);
  for (const need of ['--url', '--fallback', '--base', '--api']) if (!args.includes(need)) out.push(`demo.args의 ${need}`);
  return out;
}

/**
 * 발표 창을 꽉 찬 화면으로 바꾼다. --start-fullscreen은 newContext()로 연 창에 먹지 않아 작은 창으로 뜬다 (12-24 교육장 PC에서 확인).
 * 못 바꿔도 발표는 이어 간다 (자료에서 F)
 * @returns {Promise<boolean>}
 */
export async function fillScreen(page) {
  try {
    const cdp = await page.context().newCDPSession(page);
    const { windowId } = await cdp.send('Browser.getWindowForTarget');
    await cdp.send('Browser.setWindowBounds', { windowId, bounds: { windowState: 'fullscreen' } });
    await cdp.detach();
    return true;
  } catch {
    return false;
  }
}

/** 한 번에 하나만 켠다: 도는 동안 다시 부르면 같은 약속을 돌려준다 (리모컨을 두 번 눌러도 창이 둘 뜨지 않게) */
export function onceAtATime(run) {
  let running = null;
  return () => (running ??= Promise.resolve().then(run).finally(() => (running = null)));
}
