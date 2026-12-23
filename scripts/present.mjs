#!/usr/bin/env node
// 발표 (UX-18 7절): 발표 자료를 꽉 찬 화면으로 띄우고, DEMO 장에서 다음(리모컨 PageDown)을 누르면 배포 사이트 시연이 켜진다.
// 시연 창이 닫히면 자료가 다시 앞으로 나와 다음 장으로 넘어간다. 바탕화면 "발표" 아이콘 = scripts/present-launch.cmd
//
// 사용법: node scripts/present.mjs [--slide <n>] [--check]
//   --check  창을 띄우지 않고 준비(계정·demo.args·브라우저·배포 주소)만 본다
import { spawn } from 'node:child_process';
import { existsSync, readFileSync } from 'node:fs';
import { createRequire } from 'node:module';
import { homedir } from 'node:os';
import { join } from 'node:path';
import { pathToFileURL } from 'node:url';
import { ROOT } from './lib/common.mjs';
import { fillScreen, missingForDemo, onceAtATime, splitArgs } from './lib/demo/present.mjs';

const argv = process.argv.slice(2);
const deck = join(ROOT, 'docs', '산출물', '발표', '왜이코드-발표.html');
const argsFile = process.env.DEMO_ARGS_FILE || join(homedir(), '.vibenote', 'demo.args');
const argsLine = existsSync(argsFile) ? readFileSync(argsFile, 'utf8').split(/\r?\n/)[0] : null;
const args = splitArgs(argsLine ?? '');
const missing = missingForDemo({ env: process.env, argsLine });

let chromium;
try {
  ({ chromium } = createRequire(join(ROOT, 'frontend', 'package.json'))('playwright'));
  if (!existsSync(chromium.executablePath())) missing.push('시연용 브라우저');
} catch {
  missing.push('시연용 브라우저');
}
const base = args[args.indexOf('--base') + 1];
// 인터넷은 켠 뒤에 돌아올 수 있으므로 DEMO 장에서 다시 본다
const online = async (ms) => !args.includes('--base') || fetch(base, { signal: AbortSignal.timeout(ms) }).then((r) => r.status < 500, () => false);
const setup = [...missing];
if (!(await online(8000))) missing.push(`인터넷 또는 배포 주소(${base})`);
if (missing.length) console.log(`⚠️ 시연 준비가 덜 됐습니다: ${missing.join(' · ')}\n   scripts\\demo-setup.cmd를 실행하세요. 발표 자료는 그대로 쓸 수 있습니다`);
else console.log(`✅ 시연 준비 끝: ${base}`);
// 점검만 할 때는 process.exit()를 부르지 않고 저절로 끝나게 둔다: Windows Node 24는 바깥 주소로 fetch한 직후
// process.exit()를 부르면 libuv 단언(async.c:94)으로 죽어 종료 코드가 127이 되고, demo-setup이 "덜 끝났다"고 알린다
if (argv.includes('--check') || !chromium) process.exitCode = missing.length ? 2 : 0;
else await present();

async function present() {
  const browser = await chromium.launch({ headless: false, ignoreDefaultArgs: ['--enable-automation'] });
  const context = await browser.newContext({ viewport: null, reducedMotion: 'no-preference', locale: 'ko-KR' });
  let child = null;
  const runDemo = onceAtATime(
    () =>
      new Promise(async (resolve) => {
        if (setup.length || !(await online(4000))) return resolve(false);
        child = spawn(process.execPath, [join(ROOT, 'scripts', 'demo.mjs'), '--demo', '--auto', '--human', ...args], { cwd: ROOT, stdio: 'inherit' });
        const started = Date.now();
        child.once('error', () => resolve(false));
        // 종료 코드 2 = 창을 띄우기 전에 멈춤 (서버·계정). 장면 하나가 실패한 1은 시연은 한 것이므로 다음 장으로 간다
        child.once('exit', async (code) => {
          child = null;
          console.log(`시연 ${Math.round((Date.now() - started) / 1000)}초, 종료 코드 ${code}`);
          await page.bringToFront().catch(() => {});
          resolve(code !== 2);
        });
      }),
  );
  await context.exposeFunction('__wayDemo', runDemo);
  const page = await context.newPage();
  const n = argv.includes('--slide') ? Number(argv[argv.indexOf('--slide') + 1]) || 1 : 1;
  await page.goto(`${pathToFileURL(deck).href}#${n}`);
  if (!(await fillScreen(page))) console.log('⚠️ 전체 화면으로 바꾸지 못했습니다. 자료에서 F를 누르세요');
  console.log('▶ 발표 시작. DEMO 장에서 다음을 누르면 시연이 켜집니다. 끝낼 때는 창을 닫으세요 (Alt+F4)');
  page.once('close', () => browser.close().catch(() => {}));
  await new Promise((r) => browser.once('disconnected', r));
  child?.kill();
  process.exit(0);
}
