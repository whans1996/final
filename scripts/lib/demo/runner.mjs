// 장면 실행기 (V-3 AC4·AC13). 장면마다 상한 시간, 콘솔 error·우리 API 5xx 수집, 실패 시 스크린샷·기록을 남긴다.
// 시연(--demo, WP-14)은 같은 장면 목록을 쓰고 장면 사이에 PageDown을 기다린다(between). 상한을 넘어도 남은 장면을 건너뛰지 않고
// 새 페이지로 갈아탄 뒤(reset) 이어 간다(stopOnTimeout false): 발표가 한 장면 때문에 끝나지 않게.
// 상한을 넘은 장면의 run은 취소되지 않으므로, 그 늦은 동작이 다음 장면 화면을 건드리지 않게 페이지를 격리한다 (Codex #483).
import { mkdirSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { activeNow } from './gate.mjs';

/** 허용 목록에 걸리지 않는 문제만 남긴다. allow: [{ pattern: RegExp, reason }] */
export function unexpectedProblems(problems, allow) {
  return problems.filter((p) => !allow.some((a) => a.pattern.test(p.text)));
}

/** 응답이 우리 API의 5xx인지 (FE dev 서버가 프록시하는 /api 또는 BE 주소) */
export function isServerError(url, status, { base, api }) {
  if (status < 500) return false;
  return url.startsWith(`${api}/`) || url.startsWith(`${base}/api/`);
}

const fmtSecs = (ms) => `${(ms / 1000).toFixed(1)}s`;

/**
 * @param {object} o
 * @param {import('playwright').Page} o.page
 * @param {Array<{no, name, timeoutMs, run, needs?}>} o.scenes 돌릴 장면. needs: 기대는 장면 번호 (그 장면이 이번 실행에서 실패하면 건너뜀)
 * @param {object} o.ctx 장면이 함께 쓰는 상태 ({ base, api, … })
 * @param {Array<{pattern, reason}>} o.allow 콘솔·응답 허용 목록
 * @param {string} o.outDir 실패 기록 폴더
 * @param {boolean} [o.stopOnTimeout] 상한을 넘으면 남은 장면을 모두 건너뛸지 (--ci true, --demo false)
 * @param {(() => Promise<import('playwright').Page>)|null} [o.reset] stopOnTimeout false일 때 상한을 넘은 뒤 옛 페이지를 닫고 새 페이지를 돌려주는 동작
 * @returns {Promise<boolean>} 모두 통과했는가
 */
export async function runScenes({ page, scenes, ctx, allow, outDir, log = console.log, between = null, stopOnTimeout = true, reset = null }) {
  let problems = [];
  const watch = (p) => {
    p.on('console', (m) => {
      // 자원 로드 실패는 문구에 주소가 없어 위치 주소를 붙인다 (허용 목록이 /api/auth/refresh 401을 가려낸다)
      if (m.type() === 'error') problems.push({ kind: 'console', text: m.location()?.url ? `${m.text()} @ ${m.location().url}` : m.text() });
    });
    p.on('pageerror', (e) => problems.push({ kind: 'pageerror', text: String(e?.message || e) }));
    p.on('response', (r) => {
      if (isServerError(r.url(), r.status(), ctx)) problems.push({ kind: 'http', text: `${r.status()} ${r.request().method()} ${r.url()}` });
    });
  };
  watch(page);

  let allOk = true;
  const failed = new Set();
  let stopped = null; // 상한 초과: 그 장면이 같은 page에서 계속 돌 수 있어 남은 장면을 모두 건너뛴다
  for (const scene of scenes) {
    if (ctx.controls?.stopped) {
      log('⏹ 발표자가 시연을 멈춰 남은 장면을 돌지 않습니다 (Esc)');
      break;
    }
    const blocker = stopped ?? (scene.needs || []).find((n) => failed.has(n));
    if (blocker != null) {
      failed.add(scene.no);
      log(`⏭ ${scene.no} ${scene.name} (장면 ${blocker} 실패로 건너뜀)`);
      continue;
    }
    if (between) await between(scene);
    problems = [];
    const started = Date.now();
    let error = null;
    let timedOut = false;
    let timer;
    try {
      await Promise.race([
        scene.run(page, ctx),
        new Promise((_, reject) => {
          // 발표자가 멈춘 동안(PageUp)은 상한도 멈춘다: 울렸을 때 남은 시간이 있으면 그만큼 다시 기다린다 (DM-1 AC6)
          const deadline = activeNow(ctx.controls) + scene.timeoutMs;
          const check = () => {
            const left = deadline - activeNow(ctx.controls);
            if (left > 0) {
              timer = setTimeout(check, left);
              return;
            }
            timedOut = true;
            reject(new Error(`상한 ${fmtSecs(scene.timeoutMs)} 초과`));
          };
          check();
        }),
      ]);
    } catch (e) {
      error = e;
    } finally {
      clearTimeout(timer);
    }
    const left = unexpectedProblems(problems, allow);
    const ok = !error && left.length === 0;
    const secs = fmtSecs(Date.now() - started);
    log(`${ok ? '✅' : '❌'} ${scene.no} ${scene.name} (${secs})`);
    if (!ok) {
      allOk = false;
      failed.add(scene.no);
      if (timedOut && stopOnTimeout) stopped = scene.no;
      const dir = join(outDir, `scene-${scene.no}`);
      mkdirSync(dir, { recursive: true });
      const lines = [];
      if (error) lines.push(`오류: ${String(error?.stack || error)}`);
      for (const p of left) lines.push(`${p.kind}: ${p.text}`);
      writeFileSync(join(dir, 'problems.txt'), `${lines.join('\n')}\n`);
      await page.screenshot({ path: join(dir, 'screen.png'), fullPage: true }).catch(() => {});
      if (error) log(`     ${String(error?.message || error).split('\n')[0]}`);
      for (const p of left.slice(0, 5)) log(`     ${p.kind}: ${p.text.slice(0, 200)}`);
      log(`     기록: ${dir.replace(/\\/g, '/')}`);
      if (timedOut && !stopOnTimeout && reset) {
        const fresh = await reset().catch(() => null);
        if (fresh) {
          page = fresh;
          watch(page);
        }
      }
    }
  }
  return allOk;
}
