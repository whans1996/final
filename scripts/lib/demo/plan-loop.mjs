// 학습 루프 시연 8장면 (UX-18, docs/specs/UX-18-way-map-ui.md 7절). `demo.mjs --demo --auto --human`의 기본 대본이다.
// 로그인 코드 하나로 왜? → 지도 → 읽기 → 개념 → 확인 → 면접 → 복습을 이어 보인다. 장면 7의 답만 발표자가 말로 한다.
// 규칙은 plan.mjs와 같다: 주소 이동(h.goto)은 첫 화면과 예비 한 번, 시간이 넘치면 h.optional 단계를 건너뛴다.
import { readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { ensureLogin } from './plan.mjs';

const HERE = dirname(fileURLToPath(import.meta.url));
/** 발표자가 말하는 시간 상한. 지나면 녹음을 끝내고 이어 간다 */
export const SPEAK_LIMIT_MS = 30_000;
/** AI 채점을 기다리는 시간. 지나면 미리 받은 결과를 연다 (배포 사이트 실측 15.7초, 12-23) */
export const GRADE_LIMIT_MS = 25_000;
/** 시연에 쓰는 흐름: 이름에 이 말이 든 첫 흐름, 없으면 맨 위 흐름 */
const FLOW_WORD = '로그인';

const seen = (locator) => locator.first().isVisible().catch(() => false);
/** ms 안에 보이는지 */
const appears = (locator, ms) => locator.first().waitFor({ timeout: ms }).then(() => true, () => false);

/** 흐름 단원(메뉴 없는 화면)에 있으면 X로 나온다. 풀던 문제를 두고 떠날지 물으면 떠난다 */
async function leaveUnit(h, page) {
  const back = page.locator('[data-action=flow-back]');
  if (!(await seen(back))) return;
  await h.click(back);
  const ask = page.getByRole('button', { name: '떠나기', exact: true });
  await Promise.race([page.locator('[data-role=journey-rail]').first().waitFor(), ask.first().waitFor()]);
  if (await seen(ask)) await h.click(ask);
}

/** 준비한 분석을 연다. 장면을 넘기거나 하나만 돌려도 이어지게 뒤 장면마다 먼저 부른다 */
async function ensureAnalysis(h, page, ctx) {
  ctx.analysisId = ctx.fallback;
  await ensureLogin(h, page, ctx);
  const here = new URL(page.url()).pathname.match(/^\/analyses\/(\d+)(\/|$)/)?.[1] === String(ctx.analysisId);
  if (here) return;
  await leaveUnit(h, page);
  // 내 길에는 탭 줄이 없다: 분석 요청에서 왔으면 탭으로, 아니면 내 길의 "내 프로젝트 전체"로 간다
  if (!new URL(page.url()).pathname.startsWith('/analyses')) {
    await h.nav('내 길', '/dashboard');
    await h.click(page.locator('[data-action=all-projects]'));
  } else await h.nav('내 프로젝트', '/analyses');
  await page.locator('a[data-analysis-id]').first().waitFor().catch(() => {});
  const link = page.locator(`a[href$="/analyses/${ctx.analysisId}"]`);
  if (await seen(link)) await h.click(link);
  else {
    ctx.log(`     ⚠️ 목록에 준비한 분석 #${ctx.analysisId}이 보이지 않아 주소로 엽니다`);
    ctx.navFallbacks = (ctx.navFallbacks || 0) + 1;
    await h.goto(`${ctx.base}/analyses/${ctx.analysisId}`);
  }
  await page.locator('[data-role=journey-rail]').first().waitFor();
}

const room = (page, key) => page.locator(`[data-role=journey-rail] [data-room=${key}]`);

/** 흐름 단원의 한 단계를 연다. 지도에서 바로 왔으면 "이 길 배우기", 아니면 배우기 방의 흐름 목록에서 고른다 */
async function openStage(h, page, ctx, stage) {
  await ensureAnalysis(h, page, ctx);
  const unit = page.locator('[data-section=flow-unit]');
  if (!(await seen(unit))) {
    const fromMap = page.locator('[data-action=city-learn]');
    if (await seen(fromMap)) await h.click(fromMap);
    else {
      await closeDrawer(h, page);
      await h.click(room(page, 'LEARN'));
      if (!(await appears(unit, 800))) {
        await h.click(page.locator('[data-tab=units]'));
        await page.locator('[data-flow-unit]').first().waitFor();
        const rows = page.locator('[data-flow-unit]');
        const named = rows.filter({ hasText: FLOW_WORD });
        await h.click(((await seen(named)) ? named : rows).first().locator('[data-action=open-flow-unit]'));
      }
    }
  }
  await unit.locator('[data-stage-panel]').waitFor();
  const panel = page.locator(`[data-section=flow-${stage}]`);
  if (!(await seen(panel))) await h.click(page.locator(`[data-flow-stage=${stage}]`));
  await panel.waitFor();
  return panel;
}

async function closeDrawer(h, page) {
  const close = page.locator('[data-role=side-drawer] [data-action=close-drawer]');
  if (await seen(close)) await h.click(close);
}

/** 장면 1: 첫 화면의 "왜?" 문제를 풀면 물음표가 느낌표로 펴진다 */
async function why(h, page, ctx) {
  await h.goto(`${ctx.base}/`);
  const quiz = page.locator('[data-role=hero-quiz]');
  await quiz.waitFor();
  await h.dwell(7_000); // 질문을 읽어 줄 시간
  await h.moveTo(300, 300);
  await h.click(quiz.locator('[data-answer=right]'));
  await page.locator('[data-role=way-hero][data-state=hit]').waitFor();
  await h.dwell(7_000);
  await h.optional('첫 화면 내리기', async () => {
    await h.scroll(840);
    await h.dwell(3_000);
    await h.scroll(-840);
  });
}

/**
 * 장면 2: 로그인 → 내 길 → 새 분석에 저장소 주소. 요청은 누르지 않는다 (AI 요금 없음).
 * 시연 창은 새 브라우저라 끝난 분석이 둘 이상이면 내 길이 프로젝트부터 묻는다: 시연 저장소를 골라 길이 보이게 한다
 */
async function start(h, page, ctx) {
  await ensureLogin(h, page, ctx);
  await page.locator('section[data-section=today-panel]').waitFor();
  const repo = String(ctx.url || '').replace(/\/+$/, '').split('/').pop();
  const mine = page.locator('[data-action=choose-project]').filter({ hasText: repo });
  if (repo && (await appears(mine, 1_500))) {
    await h.dwell(1_500);
    await h.click(mine);
    await appears(page.locator('section[data-section=continue-card]'), 5_000);
    await h.dwell(4_500);
  } else await h.dwell(6_000);
  await h.click(page.locator('[data-action=dashboard-new-analysis], [data-action=new-analysis]'));
  await h.click(page.locator('input[name=source][value=URL]'));
  await h.type(page.locator('input[name=sourceUrl]'), ctx.url);
  await h.dwell(2_000);
}

/** 장면 3: 동네 지도에서 캐릭터가 로그인 길을 건물마다 걷는다 */
async function map(h, page, ctx) {
  await ensureAnalysis(h, page, ctx);
  await h.click(room(page, 'MAP'));
  await page.locator('[data-section=city-map]').waitFor();
  const skip = page.locator('[data-action=city-tour-skip]');
  if (await appears(skip, 1_000)) await h.click(skip); // 처음 여는 계정이면 안내가 뜬다
  const flow = page.locator('[data-city-flow]').filter({ hasText: FLOW_WORD });
  if (await seen(flow)) await h.click(flow);
  const at = page.locator('[data-section=city-here]');
  await at.waitFor();
  await h.dwell(3_500);
  for (let i = 0; i < 6 && !(await seen(page.locator('[data-action=city-learn]'))); i++) {
    const before = Number(await at.getAttribute('data-stop'));
    await h.click(page.locator('[data-action=city-next]'));
    // 걸어가서 도착해야 다음 건물 설명이 나온다. 짧은 길이 처음으로 돌아가면 멈춘다
    await page.locator(`[data-section=city-here]:not([data-stop="${before}"])`).waitFor();
    if (Number(await at.getAttribute('data-stop')) < before) break;
    await h.dwell(3_200);
  }
}

/** 장면 4: 코드 줄의 "왜?"를 열며 단계를 넘긴다 */
async function read(h, page, ctx) {
  const panel = await openStage(h, page, ctx, 'read');
  // 리허설로 뒤 단계를 보고 있었으면 첫 단계로 돌아간다
  while (await seen(panel.locator('[data-action=read-prev]'))) await h.click(panel.locator('[data-action=read-prev]'));
  for (let i = 0; i < 3; i++) {
    await h.dwell(2_800);
    const pin = panel.locator('[data-action=open-why]');
    if (await seen(pin)) {
      await h.click(pin);
      await panel.locator('[data-field=why]').waitFor();
      await h.dwell(4_000);
    }
    const next = panel.locator('[data-action=read-next]');
    if (i === 2 || !(await seen(next))) break;
    let moved = false;
    await h.optional('읽기 다음 단계', async () => {
      await h.click(next);
      moved = true;
    });
    if (!moved) break;
  }
}

/** 장면 5: 그 코드에서 나온 개념을 카드로 연다 */
async function concept(h, page, ctx) {
  await ensureAnalysis(h, page, ctx);
  await leaveUnit(h, page);
  await h.click(room(page, 'LEARN'));
  await h.click(page.locator('[data-tab=concepts]'));
  const card = page.locator('li[data-concept-item] a[data-concept-id]');
  await card.first().waitFor();
  await h.dwell(2_000);
  await h.click(card);
  await page.locator('[data-role=side-drawer] [data-section=drawer-card]').waitFor();
}

/**
 * 장면 6: 확인 문제를 고르고 바로 반응을 본다. --picks가 있으면 그 번호를 고른다:
 * 문항마다 마지막 답이 맞아야 장면 7 채점 뒤 "길 완성"이 뜬다. data-choice는 섞여도 바뀌지 않는 선택지 번호(0부터)다
 */
async function check(h, page, ctx) {
  const panel = await openStage(h, page, ctx, 'check');
  const choice = panel.locator('[data-choice]').filter({ visible: true });
  const again = panel.locator('[data-action=check-again], [data-action=retry-all]');
  await panel.locator('[data-choice], [data-action=check-again], [data-action=retry-all]').first().waitFor();
  if (!(await seen(choice)) && (await seen(again))) await h.click(again);
  await choice.first().waitFor();
  for (let i = 0; i < 2; i++) {
    await h.dwell(3_000);
    const pick = panel.locator(`[data-choice="${(ctx.picks?.[i] ?? 1) - 1}"]`).filter({ visible: true });
    await h.click((await seen(pick)) ? pick : choice);
    await h.dwell(1_200);
    const next = panel.locator('[data-action=one-next]').filter({ visible: true });
    await h.click(next); // 확인하기
    await panel.locator('[data-result]').first().waitFor();
    await h.dwell(3_500);
    if (i === 1 || !(await seen(next))) break;
    let moved = false;
    await h.optional('확인 두 번째 문제', async () => {
      await h.click(next);
      moved = await appears(choice, 3_000);
    });
    if (!moved) break;
  }
}

/** 녹음을 켜고 발표자를 기다린다. 받아쓴 글이 답 칸에 들어오면 true, 마이크·받아쓰기가 안 되면 false */
async function speak(h, page, ctx, panel, answer) {
  const start = panel.locator('[data-action=voice-start]');
  if (!(await appears(start, 1_500))) return false;
  await h.click(start);
  const failed = panel.locator('[data-error=voice]');
  const recording = panel.locator('[data-voice-state=recording]');
  const consent = panel.locator('[data-action=voice-consent-agree]');
  await Promise.race([appears(consent, 6_000), appears(recording, 6_000), appears(failed, 6_000)]);
  if (await seen(consent)) await h.click(consent);
  if (!(await Promise.race([appears(recording, 6_000), appears(failed, 6_000).then(() => false)]))) return false;
  ctx.log('     🎤 발표자 차례: 답을 말하고 PageDown을 누르세요');
  await h.presenterTurn(SPEAK_LIMIT_MS);
  await h.click(panel.locator('[data-action=voice-stop]'));
  for (let i = 0; i < 60; i++) {
    if ((await answer.inputValue()).trim()) return true;
    if (await seen(failed)) return false;
    await h.dwell(200);
  }
  return false;
}

/** 새로 채점하지 못할 때 예전에 받은 채점 결과를 연다 */
async function openEarlierResult(h, panel, ctx, why) {
  const history = panel.locator('[data-action=toggle-history]');
  if (!(await seen(history))) throw new Error(`${why} 결과를 보일 수 없고 미리 받은 결과도 없습니다`);
  ctx.log(`     ⚠️ ${why} 미리 받은 결과를 엽니다`);
  await h.click(history);
}

/** 장면 7: 면접 답을 말로 하면 AI가 내 코드와 견준다. 실제 AI를 부르는 곳은 여기뿐이다 */
async function interview(h, page, ctx) {
  // 질문이 여럿이면 첫 질문에만 답한다 (다른 질문의 옛 채점 결과와 헷갈리지 않게)
  const panel = (await openStage(h, page, ctx, 'interview')).locator('article[data-question]').first();
  const answer = panel.locator('[data-input=answer]').filter({ visible: true }).first();
  const open = panel.locator('[data-action=toggle-question][aria-expanded=false]');
  await panel.locator('[data-input=answer], [data-action=toggle-question], [data-action=answer-again]').filter({ visible: true }).first().waitFor();
  if (!(await seen(answer)) && (await seen(open))) await h.click(open);
  const again = panel.locator('[data-action=answer-again], [data-action=open-composer]').filter({ visible: true });
  if (!(await appears(answer, 1_000)) && (await seen(again))) await h.click(again);
  await answer.waitFor();
  await h.dwell(2_500);

  let spoken = false;
  if (ctx.answer !== 'text') {
    try {
      spoken = await speak(h, page, ctx, panel, answer);
    } catch (e) {
      if (e?.name !== 'TimeoutError') throw e;
    }
    if (!spoken) ctx.log('     ⚠️ 마이크나 받아쓰기가 되지 않아 준비한 글로 답합니다');
  }
  if (!spoken) await h.paste(answer, readFileSync(join(HERE, 'interview-answer.txt'), 'utf8').trim());
  await h.dwell(1_500);
  const send = panel.locator('[data-action=send]').filter({ visible: true }).first();
  // 하루 피드백 횟수를 다 썼으면 버튼이 꺼져 있다: 멈추지 않고 미리 받은 결과를 연다
  if (!(await send.isEnabled())) return openEarlierResult(h, panel, ctx, '오늘 면접 피드백 횟수를 다 써서');
  await h.click(send);

  const latest = panel.locator('[data-latest]');
  if (await appears(panel.locator('[data-latest][data-status=PENDING]'), 5_000)) await appears(panel.locator('[data-latest][data-status=DONE]'), GRADE_LIMIT_MS);
  if (!(await seen(panel.locator('[data-latest][data-status=DONE]')))) {
    return openEarlierResult(h, panel, ctx, 'AI 채점이 늦어');
  }
  // 내 말 ↔ 내 코드: 시연에서 가장 보여 주고 싶은 화면이라 판정을 읽고 근거를 천천히 내려 본다
  await latest.scrollIntoViewIfNeeded();
  await h.dwell(4_000);
  for (const name of ['채점 근거 내려 보기', '채점 근거 더 내려 보기']) {
    await h.optional(name, async () => {
      await h.scroll(380);
      await h.dwell(3_500);
    });
  }
}

/** 장면 8: 길 완성 → 복습 → 내 길로 돌아와 루프를 닫는다 */
async function finish(h, page, ctx) {
  await ensureLogin(h, page, ctx);
  if (page.url().startsWith('about:')) await h.goto(`${ctx.base}/`);
  const done = page.locator('[data-role=flow-complete]');
  // 채점이 끝난 뒤 진행을 다시 받아야 떠서 잠깐 기다린다
  if (await appears(done, 2_000)) {
    await done.first().scrollIntoViewIfNeeded();
    await h.dwell(5_000);
  }
  const review = page.locator('[data-action=complete-review]');
  if (await seen(review)) await h.click(review);
  else {
    await leaveUnit(h, page);
    await h.nav('복습', '/review');
  }
  const reveal = page.locator('[data-action=reveal]');
  await h.dwell(3_000);
  await h.optional('복습 카드 답 보기', async () => {
    if (await seen(reveal)) await h.click(reveal);
    await h.dwell(4_000);
  });
  await h.nav('내 길', '/dashboard');
  await page.locator('section[data-section=today-panel]').waitFor();
}

/** 합계 240초 (spec 7절 표). 12-24: 채점 결과를 볼 시간이 없어 장면 7을 50→65초로, 그만큼 장면 1·3·5에서 5초씩 줄였다 */
export const LOOP_PLAN = [
  { no: 1, name: '랜딩: 왜? 문제', budgetSec: 25, body: why },
  { no: 2, name: '시작: 내 길·새 분석', budgetSec: 30, body: start },
  { no: 3, name: '지도 걷기', budgetSec: 25, body: map },
  { no: 4, name: '읽기', budgetSec: 30, body: read },
  { no: 5, name: '개념 카드', budgetSec: 15, body: concept },
  { no: 6, name: '확인', budgetSec: 25, body: check },
  { no: 7, name: '면접: 말로 답하기', budgetSec: 65, body: interview },
  { no: 8, name: '길 완성·복습·내 길', budgetSec: 25, body: finish },
];
