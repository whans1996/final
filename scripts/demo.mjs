#!/usr/bin/env node
// 시연 6장면 E2E 스모크 (V-3) · 시연 자동화 (WP-14)가 함께 쓰는 스크립트.
// 장면 정의는 scripts/lib/demo/scenes.mjs, 실행기는 scripts/lib/demo/runner.mjs (docs/specs/V-3-e2e-coverage-injection.md 2.2절).
//
// 사용법: node scripts/demo.mjs --ci [--scene <1~6>] [--base <FE 주소>] [--api <BE 주소>]
//   사전 조건: BE를 local,demo 프로필(mock LLM, demo 전용 DB)로, FE dev 서버를 띄운다 (docs/환경설정.md "E2E 스모크")
//   종료 코드: 0 통과 · 1 장면 실패 (기록 .harness/e2e/<시각>/) · 2 실행 전 문제 (서버·playwright 없음, 인자 오류, --demo)
import { mkdirSync, writeFileSync } from 'node:fs';
import { createRequire } from 'node:module';
import { join } from 'node:path';
import { ROOT } from './lib/common.mjs';
import { USAGE, parseDemoArgs } from './lib/demo/args.mjs';
import { runScenes } from './lib/demo/runner.mjs';
import { ALLOWED_PROBLEMS, SCENES, prepare } from './lib/demo/scenes.mjs';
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
if (opts.mode === 'demo') {
  console.log('⏭  --demo(headed·PageDown 장면 넘김 시연)는 WP-14에서 만든다. 지금은 --ci로 검사만 한다.');
  process.exit(2);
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
  if (!beOk) console.log(`⏭  BE가 응답하지 않습니다: ${opts.api}/actuator/health\n   cd backend && ./gradlew bootRun --args='--spring.profiles.active=local,demo' (demo 전용 DB, DB_URL로 지정)`);
  if (!feOk) console.log(`⏭  FE가 응답하지 않습니다: ${opts.base}\n   cd frontend && npm run dev`);
  console.log('   다른 주소면 --base·--api를 줍니다');
  process.exit(2);
}

const stamp = new Date().toISOString().replace(/[:.]/g, '-');
const outDir = join(ROOT, '.harness', 'e2e', stamp);
mkdirSync(outDir, { recursive: true });

const browser = await chromium.launch({ headless: true });
let ok = false;
try {
  // 시연과 같은 조건: 동작 줄이기를 끈다 (켜져 있으면 랜딩 투어·흐름 자동 재생이 멈춘다)
  const context = await browser.newContext({ viewport: { width: 1280, height: 860 }, reducedMotion: 'no-preference', locale: 'ko-KR' });
  const page = await context.newPage();
  page.setDefaultTimeout(30_000);
  const ctx = { base: opts.base, api: opts.api, outDir };
  const scenes = opts.scene ? SCENES.filter((s) => s.no === opts.scene) : SCENES;
  console.log(`🎬 E2E 스모크 ${scenes.length === SCENES.length ? '장면 1~6' : `장면 ${opts.scene}`} · FE ${opts.base} · BE ${opts.api}`);
  if (opts.scene) {
    try {
      await prepare(page, ctx, opts.scene);
    } catch (e) {
      // 준비 단계(가입·장면 2 분석)도 장면처럼 스크린샷·오류를 남긴다
      const dir = join(outDir, 'prepare');
      mkdirSync(dir, { recursive: true });
      writeFileSync(join(dir, 'problems.txt'), `오류: ${String(e?.stack || e)}\n`);
      await page.screenshot({ path: join(dir, 'screen.png'), fullPage: true }).catch(() => {});
      throw e;
    }
  }
  ok = await runScenes({ page, scenes, ctx, allow: ALLOWED_PROBLEMS, outDir });
} catch (e) {
  console.log(`❌ 준비 단계 실패: ${String(e?.message || e).split('\n')[0]}`);
} finally {
  await browser.close();
}
console.log(ok ? '\n결과: 통과' : `\n결과: 실패 · 기록 ${outDir.replace(/\\/g, '/')}`);
process.exit(ok ? 0 : 1);
