#!/usr/bin/env node
// 시연 6장면 E2E 스모크 (V-3) · 시연 자동화 (WP-14)가 함께 쓰는 스크립트.
// 장면 정의는 scripts/lib/demo/scenes.mjs, 실행기는 scripts/lib/demo/runner.mjs (docs/specs/V-3-e2e-coverage-injection.md 2.2절).
//
// 사용법: node scripts/demo.mjs --ci [--scene <1~6>] [--base <FE 주소>] [--api <BE 주소>]
//   사전 조건: BE를 local,demo 프로필(mock LLM, demo 전용 DB)로, FE dev 서버를 띄운다 (docs/환경설정.md "E2E 스모크")
//   종료 코드: 0 통과 · 1 장면 실패 (기록 .harness/e2e/<시각>/) · 2 실행 전 문제 (서버·playwright 없음, 인자 오류, 시연 계정 없음)
// 시연: DEMO_EMAIL=… DEMO_PASSWORD=… node scripts/demo.mjs --demo --url <GitHub 저장소> --fallback <사전 분석 ID> [--finale <ID>] [--record] [--auto]
// 자동 시연 (DM-1): … --demo --auto --human (바탕화면 시연 아이콘 = scripts/demo-launch.cmd). 장면 계획 scripts/lib/demo/plan-loop.mjs(--plan classic이면 plan.mjs), PageUp 멈춤·PageDown 넘김·Esc 중지
//   화면을 보이며 장면마다 브라우저 PageDown(또는 터미널 Enter)을 기다린다 (docs/specs/WP-14-demo-mode.md). 기록 .harness/demo/<시각>/
import { copyFileSync, mkdirSync, readdirSync, writeFileSync } from 'node:fs';
import { createRequire } from 'node:module';
import { join } from 'node:path';
import { ROOT } from './lib/common.mjs';
import { USAGE, demoAccount, parseDemoArgs } from './lib/demo/args.mjs';
import { bindControls, bindEnter, bindPageDown, createAdvanceGate, createControls } from './lib/demo/gate.mjs';
import { cursorInit } from './lib/demo/human.mjs';
import { HUMAN_PLAN, humanScenes, timingSummary } from './lib/demo/plan.mjs';
import { LOOP_PLAN } from './lib/demo/plan-loop.mjs';
import { runScenes } from './lib/demo/runner.mjs';
import { ALLOWED_PROBLEMS, prepare, scenesFor } from './lib/demo/scenes.mjs';
import { lanePorts } from './lib/lanes.mjs';

const opts = parseDemoArgs(process.argv.slice(2), lanePorts(ROOT));
if (opts.help) {
  console.log(USAGE);
  process.exit(0);
}
if (opts.error) {
  console.log(`❌ ${opts.error}\n${USAGE}`);
  process.exit(2);
}
const demo = opts.mode === 'demo';
let account = null;
if (demo) {
  // 시연 계정 (AC3). 비밀번호는 출력하지 않는다
  const r = demoAccount(process.env);
  if (r.error) {
    console.log(`❌ ${r.error}\n   시연 계정 이메일·비밀번호를 환경변수 DEMO_EMAIL·DEMO_PASSWORD로 줍니다 (셸 기록에 남지 않게 인자로 받지 않는다)`);
    process.exit(2);
  }
  account = r.account;
}

/** BE·FE가 응답하는지 (AC6). 실패하면 무엇을 띄울지 안내한다 */
async function reachable(url) {
  try {
    const r = await fetch(url, { signal: AbortSignal.timeout(5000) });
    return r.status < 500;
  } catch {
    return false;
  }
}

let chromium;
try {
  ({ chromium } = createRequire(join(ROOT, 'frontend', 'package.json'))('playwright'));
} catch {
  console.log('⏭  playwright가 frontend에 없습니다: cd frontend && npm install && npx playwright install chromium');
  process.exit(2);
}
const [beOk, feOk] = await Promise.all([reachable(`${opts.api}/actuator/health`), reachable(opts.base)]);
if (!beOk || !feOk) {
  if (!beOk)
    console.log(
      `⏭  BE가 응답하지 않습니다: ${opts.api}/actuator/health\n   cd backend && ./gradlew bootRun --args='--spring.profiles.active=local,demo' (demo 전용 DB, DB_URL로 지정)`,
    );
  if (!feOk) console.log(`⏭  FE가 응답하지 않습니다: ${opts.base}\n   cd frontend && npm run dev`);
  console.log('   다른 주소면 --base·--api를 줍니다');
  // 한쪽만 응답했으면 fetch 직후다: Windows Node 24는 바로 process.exit()를 부르면 죽어 2가 127이 된다 (present.mjs가 2로 "시연 안 함"을 가린다)
  await new Promise((r) => setTimeout(r, 300));
  process.exit(2);
}

const stamp = new Date().toISOString().replace(/[:.]/g, '-');
const outDir = join(ROOT, '.harness', demo ? 'demo' : 'e2e', stamp);
mkdirSync(outDir, { recursive: true });

// 시연(AC5)은 화면을 보이며 최대화하고 동작을 늦춘다. 검사(--ci)는 headless
const browser = await chromium.launch(demo ? { headless: false, slowMo: opts.slowMo, args: ['--start-maximized'], ignoreDefaultArgs: ['--enable-automation'] } : { headless: true });
const gate = createAdvanceGate({ auto: opts.auto });
// 창을 닫거나 브라우저가 죽으면 PageDown을 누를 곳이 없다 → 기다림을 풀어 끝낸다
browser.on('disconnected', () => gate.close());
let closeEnter = () => {};
let context;
let ok = false;
try {
  // 시연과 같은 조건: 동작 줄이기를 끈다 (켜져 있으면 랜딩 투어·흐름 자동 재생이 멈춘다)
  const common = { reducedMotion: 'no-preference', locale: 'ko-KR' };
  context = await browser.newContext(
    demo
      ? { ...common, viewport: null, ...(opts.human ? { permissions: ['microphone'] } : {}), ...(opts.record ? { recordVideo: { dir: outDir, size: { width: 1920, height: 1080 } } } : {}) }
      : { ...common, viewport: { width: 1280, height: 860 } },
  );
  const controls = opts.human ? createControls() : null;
  if (demo) {
    if (opts.human) {
      await bindControls(context, gate, controls);
      await context.addInitScript(cursorInit);
    } else await bindPageDown(context, gate);
    closeEnter = bindEnter(gate);
  }
  let page = await context.newPage();
  page.setDefaultTimeout(30_000);
  const ctx = { base: opts.base, api: opts.api, outDir, log: console.log };
  if (demo) Object.assign(ctx, { account, url: opts.url, fallback: opts.fallback, finale: opts.finale, waitSec: opts.waitSec });
  if (opts.human) Object.assign(ctx, { controls, timing: [], cursorPos: { x: 200, y: 200 }, progressSec: opts.progressSec, answer: opts.answer, picks: opts.picks });
  const all = opts.human ? humanScenes(opts.plan === 'classic' ? HUMAN_PLAN : LOOP_PLAN) : scenesFor(opts.mode, { waitSec: opts.waitSec });
  const scenes = opts.scene ? all.filter((s) => s.no === opts.scene) : all;
  const range = `장면 1~${all.length}`;
  console.log(`🎬 ${demo ? '시연' : 'E2E 스모크'} ${scenes.length === all.length ? range : `장면 ${opts.scene}`} · FE ${opts.base} · BE ${opts.api}`);
  if (opts.human) console.log(`   대본 ${opts.plan === 'classic' ? 'UX-17 6장면' : '학습 루프 8장면 (현장 분석 요청 없음)'} · 준비한 분석 #${opts.fallback}`);
  else if (demo)
    console.log(
      `   장면 2: ${opts.url} · ${opts.waitSec}초 안에 안 끝나면 사전 분석 #${opts.fallback}${opts.finale ? ` · 마무리 #${opts.finale}` : ''}${opts.auto ? ' · 자동 넘김' : ' · PageDown(또는 Enter)으로 장면 시작'}`,
    );
  if (opts.scene) {
    try {
      await prepare(page, ctx, opts.scene, opts.mode);
    } catch (e) {
      // 준비 단계(가입·장면 2 분석)도 장면처럼 스크린샷·오류를 남긴다
      const dir = join(outDir, 'prepare');
      mkdirSync(dir, { recursive: true });
      writeFileSync(join(dir, 'problems.txt'), `오류: ${String(e?.stack || e)}\n`);
      await page.screenshot({ path: join(dir, 'screen.png'), fullPage: true }).catch(() => {});
      throw e;
    }
  }
  // 시연: 장면마다 시작 전에 발표자의 넘김을 기다린다 (AC5)
  const between = demo
    ? async (scene) => {
        if (!opts.auto) console.log(`⏸ 다음: ${scene.no} ${scene.name} (PageDown)`);
        await gate.wait();
      }
    : null;
  // 시연은 상한을 넘은 장면이 있어도 첫 화면으로 돌아가 다음 장면을 이어 간다 (기대는 장면은 건너뜀)
  // 상한을 넘은 장면의 동작은 취소되지 않으므로 그 페이지를 닫고(늦은 동작은 닫힌 페이지에서 실패) 새 페이지에서 이어 간다 (Codex #483)
  const reset = demo
    ? async () => {
        await page.close().catch(() => {});
        page = await context.newPage();
        page.setDefaultTimeout(30_000);
        await page.goto(opts.base).catch(() => {});
        return page;
      }
    : null;
  ok = await runScenes({ page, scenes, ctx, allow: ALLOWED_PROBLEMS, outDir, between, stopOnTimeout: !demo, reset });
  if (opts.human) {
    // AC4: 장면별 실제 시간과 합계
    const summary = timingSummary(ctx.timing);
    writeFileSync(join(outDir, 'timing.json'), `${JSON.stringify({ scenes: ctx.timing, total: summary.total, within: summary.within, navFallbacks: ctx.navFallbacks || 0 }, null, 2)}\n`);
    console.log(`⏱ 장면별 시간\n${summary.text}${ctx.navFallbacks ? `\n   ⚠️ 메뉴를 못 찾아 주소로 간 횟수 ${ctx.navFallbacks}` : ''}`);
    if (controls.stopped) {
      // AC6: Esc면 브라우저를 그대로 두고 사람이 이어서 조작한다. 창을 닫으면 끝난다
      console.log('⏹ 시연을 멈췄습니다. 브라우저를 닫으면 끝납니다');
      await new Promise((r) => (browser.isConnected() ? browser.once('disconnected', r) : r()));
    }
  }
  if (demo && !opts.auto) {
    console.log('⏸ 끝: PageDown(또는 Enter)으로 브라우저를 닫습니다');
    await gate.wait();
  }
} catch (e) {
  console.log(`❌ 준비 단계 실패: ${String(e?.message || e).split('\n')[0]}`);
} finally {
  closeEnter();
  await context?.close().catch(() => {}); // 녹화는 context를 닫아야 파일이 완성된다
  await browser.close();
}
if (demo && opts.record) {
  console.log(`🎞  녹화: ${outDir.replace(/\\/g, '/')} (webm)`);
  // 끝까지 통과한 자동 시연 녹화는 발표 자료 옆에 예비 영상으로 둔다 (발표 자료 DEMO 장에서 V). 커밋하지 않는다
  const [video] = readdirSync(outDir).filter((f) => f.endsWith('.webm'));
  if (ok && opts.human && !opts.scene && video) {
    copyFileSync(join(outDir, video), join(ROOT, 'docs', '산출물', '발표', '시연-예비영상.webm'));
    console.log('   예비 영상으로 저장: docs/산출물/발표/시연-예비영상.webm (발표 자료 DEMO 장에서 V)');
  }
}
console.log(ok ? '\n결과: 통과' : `\n결과: 실패 · 기록 ${outDir.replace(/\\/g, '/')}`);
process.exit(ok ? 0 : 1);
