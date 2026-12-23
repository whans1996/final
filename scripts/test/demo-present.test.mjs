// 발표 자료에서 시연 켜기 (UX-18 AC21, docs/specs/UX-18-way-map-ui.md 7절)
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { test } from 'node:test';
import { ROOT } from '../lib/common.mjs';
import { fillScreen, missingForDemo, onceAtATime, splitArgs } from '../lib/demo/present.mjs';

const LINE = '--url https://github.com/o/r --fallback 12 --base https://a.b --api https://a.b';

test('UX18 AC21 demo.args 한 줄을 인자로 나눈다 (따옴표는 한 덩어리)', () => {
  assert.deepEqual(splitArgs('  --url  https://x/y --out "a b"\r'), ['--url', 'https://x/y', '--out', 'a b']);
  assert.deepEqual(splitArgs(''), []);
});

test('UX18 AC21 준비가 덜 됐으면 무엇이 없는지 말하고 비밀번호 값은 드러내지 않는다', () => {
  assert.deepEqual(missingForDemo({ env: { DEMO_EMAIL: 'a', DEMO_PASSWORD: 'pw-secret' }, argsLine: LINE }), []);
  const out = missingForDemo({ env: { DEMO_PASSWORD: 'pw-secret' }, argsLine: '--url x' }).join();
  assert.match(out, /시연 계정/);
  assert.match(out, /--fallback/);
  assert.doesNotMatch(out, /pw-secret/);
  assert.equal(missingForDemo({}).length, 5);
});

test('UX18 AC21 리모컨을 두 번 눌러도 시연은 하나만 켜지고, 끝나면 다시 켤 수 있다', async () => {
  let n = 0;
  const run = onceAtATime(() => new Promise((r) => setTimeout(() => r(++n), 20)));
  assert.deepEqual(await Promise.all([run(), run()]), [1, 1]);
  assert.equal(await run(), 2);
});

test('UX18 AC21 설치 파일은 비밀번호를 파일에 쓰지 않고, Windows PowerShell이 한국어를 읽게 BOM이 있다', () => {
  const buf = readFileSync(join(ROOT, 'scripts', 'demo-setup.ps1'));
  assert.deepEqual([...buf.subarray(0, 3)], [0xef, 0xbb, 0xbf]);
  const src = buf.toString('utf8');
  assert.match(src, /-AsSecureString/);
  for (const line of src.split('\n').filter((l) => /WriteAllText|Set-Content|Out-File/.test(l))) assert.doesNotMatch(line, /PASSWORD|\$sec|\$p\b/);
});

test('UX18 AC21 발표 창은 띄운 뒤 꽉 찬 화면으로 바꾸고, 못 바꿔도 멈추지 않는다', async () => {
  const sent = [];
  const cdp = { send: async (m, a) => (sent.push([m, a]), { windowId: 7 }), detach: async () => {} };
  assert.equal(await fillScreen({ context: () => ({ newCDPSession: async () => cdp }) }), true);
  assert.deepEqual(sent.at(-1), ['Browser.setWindowBounds', { windowId: 7, bounds: { windowState: 'fullscreen' } }]);
  assert.equal(await fillScreen({ context: () => ({ newCDPSession: async () => { throw new Error('x'); } }) }), false);
  assert.match(readFileSync(join(ROOT, 'scripts/present.mjs'), 'utf8'), /await fillScreen\(page\)/);
});
