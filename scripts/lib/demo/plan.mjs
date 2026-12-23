// 자동 시연 장면 계획 (DM-1, docs/specs/DM-1-auto-demo.md 3절). `demo.mjs --demo --auto --human`이 돈다.
// 기본 대본은 plan-loop.mjs(학습 루프 8장면, UX-18)다. 아래 6장면은 UX-17 화면으로 발표할 때 쓴다 (`--plan classic`). 규칙:
//  - 주소 이동(h.goto)은 장면 1의 첫 화면만 쓴다. 나머지는 h.nav(메뉴 이름)·링크·탭을 누른다 (AC3, 테스트가 센다)
//  - 장면 예산(budgetSec)보다 빨리 끝나면 마지막 화면에 머물고, 15초 넘기면 h.optional 단계를 건너뛴다 (AC5)
//  - 선택자는 보존 목록 README의 시연 E2E 선택자를 쓴다 (B 새 UI가 남긴다)
import { readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { SceneSkipped, activeNow, runInterruptible } from './gate.mjs';
import { createHuman } from './human.mjs';

const HERE = dirname(fileURLToPath(import.meta.url));

/** 합계 목표 (AC4·AC5): 240초, 3분 45초~4분 15초 */
export const TOTAL_TARGET_SEC = 240;
export const TOTAL_RANGE_SEC = [225, 255];
/** 예산을 이만큼 넘기면 생략 가능 단계를 건너뛴다 */
export const OVERRUN_MS = 15_000;
/** 앞 장면이 밀린 시간을 한 장면의 머무름에서 이만큼까지 만회한다 */
export const CATCH_UP_MS = 5_000;

const openLanding = (h, ctx) => h.goto(`${ctx.base}/`);

/** 장면 1: 랜딩 히어로의 코드 지도 투어가 스스로 넘어가는 것을 보이고 천천히 내린다 */
async function problem(h, page, ctx) {
  await openLanding(h, ctx);
  await page.getByRole('region', { name: '샘플 코드 지도 둘러보기' }).waitFor();
  await h.moveTo(160, 160); // 투어 영역에 커서를 두면 투어가 멈춘다 → 가장자리에 둔다
  await page.locator('[data-tour-step="2"]').waitFor({ timeout: 15_000 });
  await h.dwell(6_000);
  await h.optional('랜딩 내리기', () => h.scroll(900));
}

/**
 * 로그인하지 않았으면 한다. 장면 2를 로그인 도중에 넘겨도(PageDown) 뒤 장면이 이어지게 장면마다 먼저 부른다 (Codex #620).
 * 장면 하나만 돌려(--scene 2) 빈 탭이면 첫 화면부터 연다
 */
export async function ensureLogin(h, page, ctx) {
  if (ctx.loggedIn) return;
  if (page.url() === 'about:blank') await openLanding(h, ctx);
  if (!new URL(page.url()).pathname.startsWith('/login')) await h.click(page.getByRole('link', { name: '로그인', exact: true }));
  await h.type(page.getByLabel('이메일'), ctx.account.email);
  await h.type(page.getByLabel('비밀번호'), ctx.account.password, { secret: true });
  await h.click(page.getByRole('button', { name: '로그인', exact: true }));
  await page.waitForURL((url) => !url.pathname.startsWith('/login'));
  ctx.loggedIn = true;
}

/** 장면 2: 로그인 → 분석 요청에 저장소 주소를 한 자씩 → 진행 화면을 보이고 → 내 분석 목록의 사전 분석을 연다 (1.1절 결정 2) */
async function startAnalysis(h, page, ctx) {
  ctx.analysisId = ctx.fallback; // 이 장면을 도중에 넘겨도 뒤 장면은 사전 분석을 쓴다 (Codex #620)
  await ensureLogin(h, page, ctx);

  await h.nav('내 프로젝트', '/analyses'); // 분석 요청·팀은 "내 프로젝트"의 탭이다 (UX-17)
  await h.nav('분석 요청', '/analyses/new');
  await h.click(page.locator('input[name=source][value=URL]'));
  await h.type(page.locator('input[name=sourceUrl]'), ctx.url);
  await h.click(page.locator('input[name=consent]'));
  const submit = page.getByRole('button', { name: '분석 요청' });
  if (await submit.isDisabled()) {
    ctx.log('     ⚠️ 분석 요청 버튼이 꺼져 있어 요청 없이 사전 분석으로 갑니다');
  } else {
    await h.click(submit);
    await page.waitForFunction(() => /\/analyses\/\d+/.test(location.pathname) || document.querySelector('[role=alert]'));
    if (/\/analyses\/\d+/.test(new URL(page.url()).pathname)) {
      await page.locator('[data-section=progress-steps], [data-message=done], [data-message=failed]').first().waitFor();
      await h.dwell(ctx.progressSec * 1000);
    }
  }

  // 미리 만든 사전 분석으로 넘어간다
  await openAnalysis(h, page, ctx);
}

/** 내 분석 목록에서 사전 분석을 누른다. 장면 하나만 돌릴 때(--scene)는 장면 시작에 이 화면으로 온다 */
async function openAnalysis(h, page, ctx) {
  await h.nav('내 프로젝트', '/analyses');
  const link = page.locator(`a[href$="/analyses/${ctx.analysisId}"]`);
  // 목록을 불러온 뒤에 찾는다 (분석 카드는 data-analysis-id)
  await page.locator('a[data-analysis-id]').first().waitFor().catch(() => {});
  // 장면 5가 열 프로젝트: 화면이 로그인한 채로 부른 상세 응답에서 읽는다. page.request로 따로 부르면 인증이 없어 project가 null이다 (Codex #620)
  const loaded = page
    .waitForResponse((r) => r.ok() && r.request().method() === 'GET' && new URL(r.url()).pathname === `/api/analyses/${ctx.analysisId}`)
    .then((r) => r.json())
    .catch(() => null);
  if (await link.first().isVisible().catch(() => false)) await h.click(link);
  else {
    ctx.log(`     ⚠️ 목록에 사전 분석 #${ctx.analysisId} 링크가 보이지 않아 주소로 엽니다`);
    ctx.navFallbacks = (ctx.navFallbacks || 0) + 1;
    await h.goto(`${ctx.base}/analyses/${ctx.analysisId}`);
  }
  await page.locator('[data-status=badge]', { hasText: '분석 완료' }).first().waitFor();
  ctx.projectId = (await loaded)?.project?.id ?? null;
}

/** 사전 분석 화면(여정 막대)이 아니면 연다. 장면 2를 넘기면 현장 분석이 떠 있을 수 있어 주소의 번호까지 본다 */
async function ensureAnalysis(h, page, ctx) {
  await ensureLogin(h, page, ctx);
  const here = new URL(page.url()).pathname.match(/^\/analyses\/(\d+)(\/|$)/)?.[1] === String(ctx.analysisId);
  if (here && (await page.locator('[data-role=journey-rail]').first().isVisible().catch(() => false))) return;
  await openAnalysis(h, page, ctx);
}

/** 장면 3: 한눈에 → 대표 흐름 하나를 따라 읽고 → 지도 방에서 흐름 재생 */
async function workspace(h, page, ctx) {
  await ensureAnalysis(h, page, ctx);
  await page.locator('[data-role=journey-rail] [data-room=OVERVIEW][aria-current=page]').waitFor();
  await h.dwell(3_000);
  const topFlow = page.locator('[data-role=top-flow-list] [data-top-flow]');
  if (await topFlow.first().isVisible().catch(() => false)) {
    await h.click(topFlow);
    const unit = page.locator('[data-section=flow-unit]');
    // 리허설로 이미 읽은 흐름은 다음 단계(확인·내 말로)로 열린다 → 읽기 단계를 골라 같은 화면에서 시작한다 (Codex #620)
    await unit.locator('[data-stage-panel]').waitFor();
    const read = unit.locator('[data-section=flow-read]');
    if (!(await read.isVisible().catch(() => false))) await h.click(page.locator('[data-flow-stage=read]'));
    await read.waitFor();
    for (let i = 0; i < 2 && (await unit.locator('[data-action=read-next]').count()); i++) {
      await h.dwell(3_500);
      await h.click(unit.locator('[data-action=read-next]'));
    }
    await h.dwell(3_000);
  }
  await h.optional('지도 방 흐름 재생', async () => {
    await h.click(page.locator('[data-role=journey-rail] [data-room=MAP]'));
    await h.click(page.locator('[data-tab=flows]'));
    await page.locator('article[data-flow] [data-status=DONE], [data-message=no-apis], [data-message=flows-empty]').first().waitFor();
    const open = page.getByRole('button', { name: '흐름 재생 열기' });
    if (!(await open.first().isVisible().catch(() => false))) {
      // 사전 분석에 미리 만든 실행 흐름이 없으면(배포 절차는 ②에만 만든다) 빈 안내 대신 코드 지도를 보인다
      ctx.log('     ⚠️ 만들어 둔 실행 흐름이 없어 코드 지도를 보입니다 (사전 분석에서 하나 만들면 흐름 재생이 나옵니다)');
      await h.click(page.locator('[data-tab=structure]'));
      return;
    }
    await h.click(open);
    const replay = page.locator('section[data-replay]');
    const next = replay.getByRole('button', { name: '다음 단계' });
    for (let i = 0; i < 2; i++) {
      await h.dwell(3_000);
      if (!(await next.isEnabled())) break; // 짧은 흐름은 마지막 단계에서 버튼이 꺼진다 (Codex #620)
      await h.click(next);
    }
  });
}

/** 장면 4: 배우기 방 개념 → 코드 줄 형광펜 → 퀴즈 (이미 풀었으면 점수·해설만 본다) */
async function conceptsQuiz(h, page, ctx) {
  await ensureAnalysis(h, page, ctx);
  await h.click(page.locator('[data-role=journey-rail] [data-room=LEARN]'));
  await h.click(page.locator('[data-tab=concepts]'));
  // 개념의 코드 줄로 가면 형광펜이 보인다. 코드 줄이 없는 분석(mock 개념 등)은 카드를 옆 서랍으로 연다
  const lines = page.locator('[data-e2e=concept-lines]');
  const card = page.locator('li[data-concept-item] a[data-concept-id]');
  await page.locator('[data-e2e=concept-lines], li[data-concept-item] a[data-concept-id]').first().waitFor();
  await h.dwell(2_500);
  if (await lines.first().isVisible().catch(() => false)) {
    await h.click(lines);
    await page.locator('[data-section=file-detail] [data-highlighted=true]').first().waitFor();
  } else {
    await h.click(card);
    await page.locator('[data-role=side-drawer] [data-section=drawer-card]').waitFor();
  }
  await h.dwell(5_000);
  await h.optional('퀴즈', async () => {
    const close = page.locator('[data-role=side-drawer]').getByRole('button', { name: '닫기' });
    if (await close.first().isVisible().catch(() => false)) await h.click(close);
    // 코드 줄은 지도 방에서 열린다 → 퀴즈 탭이 있는 배우기 방으로 돌아온다
    await h.click(page.locator('[data-role=journey-rail] [data-room=LEARN]'));
    await h.click(page.locator('[data-tab=quiz]'));
    // 한 문항씩(기본): "퀴즈 풀기"·"다시 풀기"를 누르고 두 문항을 골라 넘긴다. 한 번에 보기면 두 문항만 고른다
    const start = page.locator('[data-action=start-quiz]');
    await page.locator('[data-action=start-quiz], [data-choice], [data-action=regenerate]').first().waitFor();
    if (await start.first().isVisible().catch(() => false)) await h.click(start);
    for (let i = 0; i < 2; i++) {
      const choice = page.locator('[data-choice]').filter({ visible: true });
      if (!(await choice.first().isVisible().catch(() => false))) break;
      await h.dwell(1_500);
      await h.click(choice);
      await h.dwell(1_200);
      const next = page.locator('[data-action=one-next]').filter({ visible: true });
      if (await next.first().isEnabled().catch(() => false)) await h.click(next);
    }
    await h.dwell(2_000);
  });
}

/** 장면 5: 면접 메뉴 → 그 분석의 프로젝트 → 자소서 탭 → 확인 기록 맨 위의 문장별 판정 */
async function coverLetter(h, page, ctx) {
  await ensureLogin(h, page, ctx);
  if (ctx.projectId == null) await openAnalysis(h, page, ctx);
  if (ctx.projectId == null) throw new Error(`분석 #${ctx.analysisId}의 프로젝트를 찾지 못했습니다`);
  await h.nav('면접 준비', '/interview');
  await h.click(page.locator(`a[data-project-id="${ctx.projectId}"]`));
  await page.waitForURL(/\/projects\/\d+\/interview/);
  // 이 화면은 최신 DONE 분석을 기본으로 고른다 → 준비한 기록이 붙은 사전 분석으로 바꾼다 (Codex #620)
  await h.select(page.locator('select[data-select=analysis]'), String(ctx.analysisId));
  await h.click(page.locator('[data-tab=cover-letter], [role=tab]:has-text("자소서")'));
  // 사전 분석에 붙은 확인 기록 맨 위를 연다 (O-1b 준비물). 없으면 시연용 자소서를 붙여 넣어 확인한다
  const history = page.locator('[data-section=history] [data-history-item]').filter({ hasText: '문장' }).filter({ hasNotText: /실패|확인 중/ });
  await page.locator('[data-section=history] [data-history-item], [data-section=history] :text("아직 확인한 자소서가 없어요")').first().waitFor();
  if (await history.count()) {
    await h.click(history.first().locator('[data-action=open]'));
  } else {
    ctx.log('     ⚠️ 확인 기록이 없어 시연용 자소서를 새로 확인합니다 (O-1b 준비물 확인)');
    const newCheck = page.locator('[data-action=new-check]');
    if (await newCheck.isVisible().catch(() => false)) await h.click(newCheck);
    const text = page.locator('textarea#cover-letter-text');
    await h.paste(text, readFileSync(join(HERE, 'cover-letter.txt'), 'utf8').trim()); // 사람도 자소서는 붙여 넣는다
    await h.dwell(1_500);
    await h.click(page.locator('[data-input=consent]'));
    await h.click(page.locator('[data-action=submit]', { hasText: '확인하기' }));
  }
  await page.locator('[data-state=done]').waitFor({ timeout: 60_000 });
  await h.dwell(4_000);
  await h.optional('문장 판정 내리기', () => h.scroll(500));
}

/** 장면 6: 팀 메뉴 → 팀 현황 → 대시보드 */
async function teamDashboard(h, page, ctx) {
  await ensureLogin(h, page, ctx);
  await h.nav('내 프로젝트', '/analyses');
  await h.nav('팀', '/teams');
  await h.click(page.locator('a[data-team-card]'));
  await h.click(page.locator('[data-action=open-status]'));
  await page.getByRole('heading', { level: 1, name: '팀 현황' }).waitFor();
  await h.dwell(5_000);
  await h.optional('팀 현황 내리기', () => h.scroll(500));
  await h.nav('대시보드', '/dashboard');
  await page.locator('section[data-section=today-panel]').waitFor();
}

/** UX-17 화면의 6장면 (`--plan classic`). budgetSec 합계 240 */
export const HUMAN_PLAN = [
  { no: 1, name: '문제', budgetSec: 25, body: problem },
  { no: 2, name: '분석 시작', budgetSec: 45, body: startAnalysis },
  { no: 3, name: '분석 워크스페이스', budgetSec: 50, needs: [2], body: workspace },
  { no: 4, name: '개념 카드·퀴즈', budgetSec: 50, needs: [2], body: conceptsQuiz },
  { no: 5, name: '자소서 확인', budgetSec: 35, needs: [2], body: coverLetter },
  { no: 6, name: '팀·대시보드', budgetSec: 35, body: teamDashboard },
];

/**
 * 계획을 실행기(runner.mjs) 장면으로 바꾼다. 장면마다 예산을 채우고(머무름), 넘김(PageDown)은 실패가 아니며,
 * 실제 시간을 ctx.timing에 남긴다 (AC4)
 */
export function humanScenes(plan = HUMAN_PLAN) {
  return plan.map((s) => ({
    no: s.no,
    name: s.name,
    needs: s.needs,
    // 상한은 예산 + 실제 화면 기다림 여유. 넘으면 실행기가 새 화면으로 다음 장면을 잇는다 (WP-14 AC11)
    timeoutMs: (s.budgetSec + 60) * 1000,
    run: async (page, ctx) => {
      const budgetMs = s.budgetSec * 1000;
      const started = activeNow(ctx.controls); // 멈춘 시간은 예산·실제 시간에 넣지 않는다 (AC6)
      ctx.sceneDeadline = started + budgetMs + OVERRUN_MS;
      let skipped = false;
      let bodyMs = null; // 머무는 시간을 뺀 동작 시간: 예산을 정할 때 본다
      try {
        await runInterruptible(ctx.controls, async (controls) => {
          const h = createHuman(page, { controls, ctx, pos: ctx.cursorPos, sleep: ctx.sleep });
          await s.body(h, page, ctx);
          bodyMs = activeNow(ctx.controls) - started;
          const left = budgetMs - Math.min(ctx.lagMs ?? 0, CATCH_UP_MS) - (activeNow(ctx.controls) - started);
          if (left > 0) await h.dwell(left);
        });
        // 합계를 계획에 맞춘다: 예산보다 늦으면 쌓이고, 만회하면 줄어든다 (AC5)
        ctx.lagMs = Math.max(0, (ctx.lagMs ?? 0) + (activeNow(ctx.controls) - started) - budgetMs);
      } catch (e) {
        if (!(e instanceof SceneSkipped)) throw e;
        skipped = true;
        ctx.log(`     ⏭ 발표자 넘김`);
      } finally {
        ctx.timing?.push({ no: s.no, name: s.name, budgetSec: s.budgetSec, sec: Math.round((activeNow(ctx.controls) - started) / 100) / 10, bodySec: bodyMs == null ? null : Math.round(bodyMs / 100) / 10, skipped });
      }
    },
  }));
}

/** 장면별 실제 시간 요약 (AC4). within: 합계가 3분 45초~4분 15초 안인가 */
export function timingSummary(timing) {
  const total = Math.round(timing.reduce((a, t) => a + t.sec, 0) * 10) / 10;
  const fmt = (s) => `${Math.floor(s / 60)}:${String(Math.round(s % 60)).padStart(2, '0')}`;
  const lines = timing.map((t) => `   ${t.no} ${t.name} ${t.sec}s / 예산 ${t.budgetSec}s${t.bodySec != null ? ` (동작 ${t.bodySec}s)` : ''}${t.skipped ? ' (넘김)' : ''}`);
  const within = total >= TOTAL_RANGE_SEC[0] && total <= TOTAL_RANGE_SEC[1];
  return { total, within, text: [...lines, `   합계 ${fmt(total)} (목표 ${fmt(TOTAL_TARGET_SEC)}, ${within ? '범위 안' : '범위 밖'})`].join('\n') };
}

