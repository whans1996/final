// 시연 6장면 (docs/점검/2026-12-04-확장계획.md 1.4절) — V-3 E2E 스모크(--ci)와 WP-14 시연(--demo)이 같은 정의를 쓴다.
// 규칙 (V-3 AC5): 기다림은 화면 조건(요소·속성·글자·분석 DONE)으로만 한다. 고정 시간 기다림 함수는 쓰지 않는다 (scripts/test/demo.test.mjs가 막는다).
// 선택자는 역할·라벨을 먼저, 없으면 화면이 이미 단 data-* 속성을 쓴다.
// CI는 mock LLM이라 장면 2는 URL 대신 DS-09 팀 저장소 ZIP으로 분석한다.
// WP-14 시연(--demo, scenesFor('demo')): 장면 2는 URL 현장 분석 → --wait초 안에 안 끝나면 사전 분석으로 넘어가고, 장면 3은 있는 흐름을 쓰고,
// 장면 5는 이전 확인 기록을 열고, 장면 6은 같은 시연 계정으로 팀을 보고, 장면 7 마무리가 바이브노트 자신 분석의 코드 지도 단계 배지를 본다
// (docs/specs/WP-14-demo-mode.md 1.1절).
// WP-5(코드 지도): 장면 3에 "■ 코드로 확인 / □ AI 해석" 표시와 코드 지도 흐름 겹치기, 장면 4에 개념 근거 → 코드 줄 이동 검사 (WP-5 AC14).
// mock 흐름 단계는 DS-02-01 파일을 가리켜 팀 저장소에서는 fileId가 없다 → 겹치기는 선택·주소·범례까지 보고, 단계 배지는 실제 LLM 시연(WP-14)에서 본다.
import { spawnSync } from 'node:child_process';
import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const HERE = dirname(fileURLToPath(import.meta.url));
const ROOT = join(HERE, '..', '..', '..');

/** 데모 회원 (DS-09 시드, 공개 비밀번호는 data/demo/README.md. 팀 "스터디메이트"의 팀원) */
const DEMO = { email: 'sprout@example.com', password: 'VibeDemo2026!' };

/** 콘솔 error·5xx 허용 목록 (AC13). 이유를 꼭 적는다 */
export const ALLOWED_PROBLEMS = [
  {
    pattern: /401[\s\S]*\/api\/auth\/refresh|\/api\/auth\/refresh[\s\S]*401/,
    reason: '비로그인으로 앱을 열면 세션 복원(POST /api/auth/refresh)이 401을 받는 것이 정상이다 (F-02 AC8, ui-check.mjs와 같은 규칙)',
  },
];

/** 서버(Asia/Seoul) 기준 오늘 YYYY-MM-DD. CI 러너는 UTC다 */
export function kstToday(now = Date.now()) {
  return new Date(now + 9 * 3600_000).toISOString().slice(0, 10);
}

/** DS-09 팀 저장소 v1을 빌더로 만들어 ZIP으로 (실행마다 새로, 저장소에 바이너리를 두지 않는다) */
function teamRepoZip(ctx) {
  if (ctx.zipPath && existsSync(ctx.zipPath)) return ctx.zipPath;
  const repo = join(ctx.outDir, 'team-repo');
  const zip = join(ctx.outDir, 'studymate-v1.zip');
  const build = spawnSync(process.execPath, [join(ROOT, 'data', 'demo', 'team-repo', 'build.mjs'), '--out', repo], { encoding: 'utf8' });
  if (build.status !== 0) throw new Error(`팀 저장소 빌드 실패: ${build.stderr || build.stdout}`);
  const archive = spawnSync('git', ['-C', repo, 'archive', '--format=zip', '--prefix=studymate/', '-o', zip, 'HEAD'], { encoding: 'utf8' });
  if (archive.status !== 0) throw new Error(`git archive 실패: ${archive.stderr}`);
  ctx.zipPath = zip;
  return zip;
}

/** 실행마다 새 회원 (하루 분석·자소서 한도가 실행끼리 쌓이지 않게). API로 가입하고 화면으로 로그인한다 */
async function signupFreshUser(page, ctx) {
  const options = await (await page.request.get(`${ctx.base}/api/auth/signup-options`)).json();
  const id = Date.now().toString(36);
  const user = { email: `e2e-${id}@example.com`, password: 'E2eSmoke2026!', nickname: `e2e_${id}`.slice(0, 20) };
  const res = await page.request.post(`${ctx.base}/api/auth/signup`, {
    data: { ...user, level: 'BEGINNER', agreeTerms: true, ageOver14: true, termsVersion: options.termsVersion },
  });
  if (res.status() === 429) {
    // 가입 제한은 IP당 10분 5회 (FE 프록시를 거치면 모두 127.0.0.1). 실행·--scene 3~5마다 한 번씩 가입한다
    throw new Error('가입 제한(429): 10분 기다리거나 BE를 AUTH_SIGNUP_LIMIT=100으로 다시 띄운다 (docs/환경설정.md "E2E 스모크")');
  }
  if (!res.ok()) throw new Error(`가입 실패 ${res.status()}: ${await res.text()}`);
  ctx.user = user;
  return user;
}

/**
 * fn이 던진 오류의 메시지·stack에서 secret을 ***로 바꿔 다시 던진다 (WP-14 AC3).
 * Playwright는 동작 로그에 fill("<값>")을 그대로 적고, 실행기는 오류 stack을 problems.txt에 쓴다
 */
export async function withSecretHidden(secret, fn) {
  try {
    return await fn();
  } catch (e) {
    if (!secret) throw e;
    const hide = (text) =>
      String(text ?? '')
        .split(secret)
        .join('***');
    const safe = new Error(hide(e?.message ?? e));
    safe.stack = hide(e?.stack ?? safe.stack);
    throw safe;
  }
}

async function login(page, ctx, { email, password }) {
  await withSecretHidden(password, async () => {
    await page.goto(`${ctx.base}/login`);
    await page.getByLabel('이메일').fill(email);
    await page.getByLabel('비밀번호').fill(password);
    await page.getByRole('button', { name: '로그인', exact: true }).click();
    await page.waitForURL((url) => !url.pathname.startsWith('/login'));
  });
}

async function logout(page, ctx) {
  await page.context().clearCookies();
  await page.goto(`${ctx.base}/`);
}

/** 장면 2의 결과(분석 DONE)를 만든다. --scene 3~5가 준비로 부른다 */
async function analyzeTeamRepo(page, ctx) {
  const zip = teamRepoZip(ctx);
  await signupFreshUser(page, ctx);
  await login(page, ctx, ctx.user);
  await page.goto(`${ctx.base}/analyses/new`);
  await page.locator('input[name=file][type=file]').setInputFiles(zip);
  await page.locator('input[name=consent]').check();
  await page.getByRole('button', { name: '분석 요청' }).click();
  await page.waitForURL(/\/analyses\/\d+/);
  ctx.analysisId = Number(new URL(page.url()).pathname.match(/\/analyses\/(\d+)/)[1]);
  // 진행 화면(단계·진행률) 또는 이미 끝난 화면. mock은 첫 폴링 전에 끝날 수 있어 진행 기록 줄은 요구하지 않는다
  await page.locator('[data-section=progress-steps], [data-message=done]').first().waitFor();
  await page.locator('[data-message=done]').waitFor({ timeout: 170_000 });
}

/** 장면 3 본문. 시연(reuseFlows)은 사전 분석에 이미 있는 흐름을 쓰고, 실제 LLM이 수준 설명을 만드는 동안을 더 오래 기다린다 */
async function workspaceScene(page, ctx, { reuseFlows, levelTimeoutMs }) {
  // 실행 흐름: API 하나로 흐름을 만들고 재생하면 지금 단계 표시가 다음 단계로 옮겨 간다 (U-1a).
  // mock 흐름 fixture는 DS-02-01 파일을 가리켜 팀 저장소에서는 코드 줄(형광펜 줄)이 없다 → 코드 줄 형광펜은 실제 LLM 시연(WP-14)에서 본다
  // FR-1a: 결과 탭은 방으로 나뉘었다 (실행 흐름·코드 지도·파일 = 지도 방 /map, 개념 = 배우기 방 /learn)
  await page.goto(`${ctx.base}/analyses/${ctx.analysisId}/map?tab=flows`);
  // API 선택지는 흐름 목록을 불러온 뒤에 그려진다 → 보이면 이미 만든 흐름도 화면에 있다 (응답 본문은 캐시 304일 수 있어 화면으로 본다)
  await page.locator('input[data-api], [data-message=no-apis]').first().waitFor();
  const hasDone = (await page.locator('article[data-flow] [data-status=DONE]').count()) > 0;
  if (!(reuseFlows && hasDone)) {
    await page.locator('input[data-api]:not([disabled])').first().check();
    await page.locator('[data-action=request-flows]').click();
  }
  await page.locator('article[data-flow] [data-status=DONE]').first().waitFor({ timeout: levelTimeoutMs });
  await page.getByRole('button', { name: '흐름 재생 열기' }).first().click();
  const replay = page.locator('section[data-replay]');
  const current = replay.locator('button[data-step-chip][aria-current=step]');
  await current.waitFor();
  const firstStep = await current.getAttribute('aria-label');
  if (!/^1단계/.test(firstStep || '')) throw new Error(`재생 첫 단계가 1단계가 아니다: ${firstStep}`);
  await replay.getByRole('button', { name: '다음 단계' }).click();
  await page.waitForFunction(() =>
    /^2단계/.test(document.querySelector('section[data-replay] button[data-step-chip][aria-current=step]')?.getAttribute('aria-label') || ''),
  );
  const progress = (await replay.locator('[data-replay-progress]').textContent()).trim();
  if (!/^2\s*\/\s*\d+/.test(progress)) throw new Error(`재생 진행 표시가 2 / N이 아니다: ${progress}`);
  // WP-5 AC8: 재생 중 단계에 ■ 또는 □ 표시
  const mark = ((await replay.locator('[data-e2e=grade-mark]').first().textContent()) || '').trim();
  if (!/[■□]/.test(mark)) throw new Error(`재생 단계에 ■□ 근거 표시가 없다: "${mark}"`);

  // WP-5 AC6: 코드 지도 탭에서 흐름을 겹치면 주소에 flow가 붙고 범례가 흐름 선로를 설명한다.
  // 흐름 파일이 지도에 없으면 "이 흐름의 파일이 지도에 없어요"가 뜬다. 둘 중 하나면 통과 (Codex #434).
  // 범례는 접혀 있어(UC-4 M4) 펼쳐서 본다. NU-2 AC6부터 mock 흐름 단계도 이 분석 파일을 가리켜 보통 범례 쪽이다
  // AX-1 AC18: 코드 지도 기본 보기는 층 지도라 흐름 겹치기가 있는 "파일 관계" 보기로 바꾼다
  await page.goto(`${ctx.base}/analyses/${ctx.analysisId}/map?tab=structure`);
  await page.locator('[data-role=other-views] summary').click(); // UX-7 AC38: 폴더로 보기는 "다른 보기 ▾" 안
  await page.locator('[data-role=other-views] [data-view=graph]').click();
  const overlay = page.locator('[data-e2e=flow-overlay]');
  await overlay.waitFor();
  const flowValue = await overlay.locator('option:not([value=""])').first().getAttribute('value');
  await overlay.selectOption(flowValue);
  await page.waitForURL((url) => url.searchParams.get('flow') === flowValue);
  // AU-1 AC21: 그림 범례는 늘 보이고, 글 범례(흐름 선로 설명)는 "범례 자세히" 안에 접혀 있다
  await page.getByRole('button', { name: '범례 자세히' }).click();
  await page.locator('[data-role=legend]:has-text("굵은 선 = 흐름"), [data-message=flow-off-map]').first().waitFor();

  // 수준 전환 (WP-6 F3): 입문 → 주니어로(지금이 입문이 아니면 입문으로) 바꾸면 같은 파일의 설명 글이 바뀐다. mock은 빨라 "만드는 중"은 요구하지 않는다
  await page.goto(`${ctx.base}/analyses/${ctx.analysisId}/map?tab=files`);
  const summarySel = '[data-section=file-detail] [data-paragraph=summary] [data-text=paragraph]';
  await page.locator('[data-file-id]').first().click();
  // AU-1 AC30: AI 설명은 기본으로 펼쳐져 있다 ("내 말로 설명하기"는 그 아래 선택 칸).
  // UX-7 AC56: 입문·주니어 내 분석은 해설 전에 "먼저 내 말로 써 보기 / 바로 보기"를 고른다 (분석마다 기억) → 시연은 바로 보기
  const showExplain = page.locator('[data-section=explain-gate] [data-action=show-explain]');
  await page.locator(`${summarySel}, [data-section=explain-gate] [data-action=show-explain]`).first().waitFor();
  if (await showExplain.count()) await showExplain.first().click();
  await page.locator(summarySel).first().waitFor();
  const original = (await page.locator(summarySel).first().textContent()).trim();
  // AX-1 AC40: 수준 3칸은 머리 한 줄 바의 ▾ 안에 있다
  const details = page.locator('[data-action=toggle-result-details]');
  if ((await details.getAttribute('aria-expanded')) !== 'true') await details.click();
  await page.locator('button[data-level=JUNIOR]').waitFor();
  const pressedLevel = page.locator('button[data-level][aria-pressed=true]');
  const pressed = (await pressedLevel.count()) ? await pressedLevel.first().getAttribute('data-level') : null;
  const target = pressed === 'JUNIOR' ? 'BEGINNER' : 'JUNIOR';
  const button = page.locator(`button[data-level=${target}]`);
  await button.click();
  // 만들기가 끝나면(방금 만듦 표시 또는 바로 전환) 그 수준으로 보이게 한다
  await page
    .locator(`button[data-level=${target}][aria-pressed=true], button[data-level=${target}] [data-mark=just-made]`)
    .first()
    .waitFor({ timeout: levelTimeoutMs });
  if ((await button.getAttribute('aria-pressed')) !== 'true') await button.click();
  await page.waitForFunction(
    ([sel, prev]) => {
      const el = document.querySelector(sel);
      const text = el?.textContent.trim();
      return text && text !== prev && !document.querySelector('[data-state=level-pending]');
    },
    [summarySel, original],
    { timeout: levelTimeoutMs },
  );
}

/**
 * 분석 결과 첫 화면 (FR-1a AC1): 한눈에 방(/analyses/:id). 왼쪽 여정 막대(방 네 개)와 프로젝트 신분증,
 * 대표 흐름 목록(흐름이 있거나 고르는 중)이나 "흐름 없음" 줄이 그려질 때까지 기다린다
 */
async function analysisHome(page) {
  await page.locator('[data-role=journey-rail] [data-room=OVERVIEW][aria-current=page]').waitFor();
  await page.locator('[data-section=project-id]').waitFor();
  await page
    .locator('[data-role=top-flow-list] [data-top-flow], [data-state=flow-picking], [data-section=flow-none]')
    .first()
    .waitFor();
}

/**
 * 흐름 하나 (UX-8 AC40): 첫 흐름을 열어 읽기(단계 끝까지) → 확인 문제(모두 골라 제출) → 내 말로(글을 보내 첨삭 결과)까지 간다.
 * 흐름 단원 화면이 아니면(스위치 꺼짐·흐름 없음) 하지 않는다. 시연(--demo) 장면 2는 사전 분석으로 가므로 아직 넣지 않았다 (REL-1 대본에서 정한다). 확인 문제 정답 여부는 보지 않는다 (mock 문항, 다음 단계로 넘어가는지만)
 */
async function flowUnitWalk(page) {
  if (await page.locator('[data-section=flow-none]').count()) return;
  // 전체 실행 FLOWS가 끝나 대표 흐름이 나올 때까지 (고르는 중이면 3초 폴링). 누르면 배우기 방 /learn/:unitId (FR-1a AC1)
  await page.locator('[data-role=top-flow-list] [data-top-flow]').first().waitFor({ timeout: 120_000 });
  await page.locator('[data-role=top-flow-list] [data-top-flow]').first().click();
  await page.waitForURL(/\/analyses\/\d+\/learn\/\d+/);
  const unit = page.locator('[data-section=flow-unit]');
  // 읽기: 마지막 단계까지 넘기고 "다 읽었어요"
  await unit.locator('[data-section=flow-read]').waitFor();
  const readNext = unit.locator('[data-action=read-next]');
  while (await readNext.count()) await readNext.click();
  await unit.locator('[data-action=read-done]').click();
  // 확인: 문항마다 첫 보기를 고르고 넘겨 제출한다
  const check = unit.locator('[data-section=flow-check]');
  await check.waitFor();
  const oneNext = check.locator('[data-action=one-next]');
  if (await oneNext.count()) {
    for (let i = 0; i < 10 && !(await check.locator('[data-role=one-done]').count()); i++) {
      const choice = check.locator('[data-choice]').first();
      if ((await choice.count()) && (await oneNext.isDisabled())) await choice.click();
      await oneNext.click();
    }
    await check.locator('[data-role=one-done]').waitFor();
  }
  // 내 말로: 단계 버튼으로 옮겨 글을 보내고 첨삭 결과를 기다린다
  await unit.locator('[data-flow-stage=explain]').click();
  const explain = unit.locator('[data-section=flow-explain]');
  await explain.locator('[data-field=flow-explain-text]').fill(
    '요청이 컨트롤러로 들어오면 서비스가 입력을 검사하고 저장소에 저장한 뒤 결과를 응답으로 돌려준다.',
  );
  await explain.locator('[data-action=send-flow-explain]').click();
  await explain.locator('[data-section=flow-explain-result]').waitFor({ timeout: 60_000 });
}

/** @type {Array<{ no: number, name: string, timeoutMs: number, needs?: number[], run: (page, ctx) => Promise<void> }>} */
export const SCENES = [
  {
    no: 1,
    name: '문제',
    timeoutMs: 60_000,
    // 샘플 체험 화면(UX-16: 랜딩에서 옮김)의 코드 지도 투어가 스스로 다음 단계로 넘어간다 (WP-12b). 영역에 마우스·포커스를 두면 멈추므로 건드리지 않는다
    run: async (page, ctx) => {
      await page.goto(`${ctx.base}/`);
      await page.getByRole('link', { name: '샘플 체험', exact: true }).first().click();
      const tour = page.getByRole('region', { name: '샘플 코드 지도 둘러보기' });
      await tour.scrollIntoViewIfNeeded();
      await page.locator('[data-tour-step="1"][data-tour-state="playing"]').waitFor();
      await page.locator('[data-tour-step="2"]').waitFor({ timeout: 15_000 });
    },
  },
  {
    no: 2,
    name: '분석 시작',
    timeoutMs: 180_000,
    run: async (page, ctx) => {
      await analyzeTeamRepo(page, ctx);
      await page.locator('[data-status=badge]', { hasText: '분석 완료' }).first().waitFor();
      await analysisHome(page);
      await flowUnitWalk(page);
    },
  },
  {
    no: 3,
    needs: [2],
    name: '분석 워크스페이스',
    timeoutMs: 120_000,
    run: (page, ctx) => workspaceScene(page, ctx, { reuseFlows: false, levelTimeoutMs: 60_000 }),
  },
  {
    no: 4,
    needs: [2],
    name: '개념 카드·퀴즈',
    timeoutMs: 120_000,
    run: async (page, ctx) => {
      // 퀴즈: 모든 문항에 답하고 제출하면 점수·정답·해설이 공개된다
      await page.goto(`${ctx.base}/analyses/${ctx.analysisId}/quiz`);
      const questions = page.locator('li[data-question]');
      await questions.first().waitFor();
      for (const q of await questions.all()) await q.locator('label[data-choice]').first().click();
      await page.locator('[data-action=submit]').click();
      await page.locator('[data-message=score]').waitFor();
      await page.locator('[data-part=explanation]').first().waitFor();

      // WP-5 AC10: 개념 탭에서 코드로 확인한 등장 위치를 누르면 파일 탭 주소에 lines가 붙고 그 줄이 형광펜으로 칠해진다
      await page.goto(`${ctx.base}/analyses/${ctx.analysisId}/learn?tab=concepts`);
      await page.locator('[data-e2e=concept-lines]').first().click();
      await page.waitForURL((url) => url.searchParams.get('tab') === 'files' && /^\d+(-\d+)?$/.test(url.searchParams.get('lines') || ''));
      await page.locator('[data-section=file-detail] [data-highlighted=true]').first().waitFor();

      // 개념 카드: 분석의 개념 탭에서 카드를 열고, 오늘 복습으로 잡으면 평가 버튼 4개에 다음 날짜가 보인다 (WP-7 P4)
      await page.goto(`${ctx.base}/analyses/${ctx.analysisId}/learn?tab=concepts`);
      const card = page.locator('li[data-concept-item] a[data-concept-id]').first();
      const name = (await card.locator('[data-field=name]').textContent()).trim();
      // FR-1a AC7: 개념을 누르면 화면을 옮기지 않고 옆 서랍에 카드가 열린다 → "카드 화면으로"로 카드 상세에 간다
      await card.click();
      const drawerCard = page.locator('[data-role=side-drawer] [data-section=drawer-card]');
      await drawerCard.locator('[data-field=drawer-card-name]', { hasText: name }).waitFor();
      await drawerCard.locator('[data-action=drawer-card-open]').click();
      await page.getByRole('heading', { level: 1, name }).waitFor();
      // 복습 상태는 따로 불러오므로 세 상태(오늘 복습·계획 있음·계획 없음) 중 하나가 보일 때까지 기다린 뒤 고른다
      const due = page.locator('[data-review-due]');
      const reviewState = '[data-review-due], [data-review-planned], [data-action=add-review-plan]';
      await page.locator(reviewState).first().waitFor();
      if (await page.locator('[data-action=add-review-plan]').isVisible()) {
        // 추가해도 버튼은 남고 안내 문구만 더해진다 → 안내를 기다린 뒤 다시 불러와 계획 있음 상태로 본다
        await page.locator('[data-action=add-review-plan]').click();
        await page.locator('[data-message=review-plan-added]').waitFor();
        await page.reload();
        await page.locator('[data-review-due], [data-review-planned]').first().waitFor();
      }
      if (!(await due.isVisible())) {
        await page.locator('[data-action=change-plan-date]').click();
        await page.locator('input[data-role=plan-date]').fill(kstToday());
        await page.locator('[data-action=save-plan-date]').click();
      }
      const grades = page.getByRole('group', { name: '복습 평가' });
      await grades.waitFor();
      for (const grade of ['AGAIN', 'HARD', 'GOOD', 'EASY']) {
        const text = (await grades.locator(`button[data-grade=${grade}]`).textContent()).trim();
        if (!/\d/.test(text)) throw new Error(`복습 평가 ${grade} 버튼에 다음 날짜가 없다: "${text}"`);
      }
    },
  },
  {
    no: 5,
    needs: [2],
    name: '자소서 검증',
    timeoutMs: 120_000,
    // 팀이 쓴 시연용 자소서 (scripts/lib/demo/cover-letter.txt. 실제 자소서·eval 데이터가 아니다, 절대 규칙 11)
    run: async (page, ctx) => {
      await page.goto(`${ctx.base}/interview`);
      await page.locator('a[data-project-id]').first().click();
      await page.waitForURL(/\/projects\/\d+\/interview/);
      const url = new URL(page.url());
      url.searchParams.set('tab', 'cover-letter');
      await page.goto(url.toString());
      await submitCoverLetter(page);
      await expectCoverLetterResult(page);
    },
  },
  {
    no: 6,
    name: '팀·대시보드',
    timeoutMs: 60_000,
    // demo 시드 팀 "스터디메이트"의 팀원(sprout)으로 팀 현황과 오늘 할 일을 본다 (WP-10). ZIP 분석은 팀 프로젝트가 되지 않아
    // 담당 지도는 "팀 프로젝트를 등록하면" 안내 상태일 수 있다 (팀 프로젝트 담당 지도는 URL 분석, WP-14 사전 분석)
    run: async (page, ctx) => {
      await logout(page, ctx);
      await login(page, ctx, DEMO);
      await page.goto(`${ctx.base}/teams`);
      await page.locator('a[data-team-card]', { hasText: '스터디메이트' }).first().click();
      await teamStatusAndDashboard(page, ctx);
    },
  },
];

/** 장면 6 뒤쪽: 팀 화면에서 팀 현황을 열고 담당 지도·멤버 행을 본 뒤 대시보드 오늘 할 일을 본다 */
async function teamStatusAndDashboard(page, ctx) {
  await page.locator('[data-action=open-status]').click();
  await page.getByRole('heading', { level: 1, name: '팀 현황' }).waitFor();
  await page.locator('section[data-section=ownership-map]').waitFor();
  await page.locator('[data-member-row] [data-role=me]').waitFor();
  const members = await page.locator('[data-member-row]').count();
  if (members < 2) throw new Error(`팀 멤버 행이 ${members}개`);
  await page.goto(`${ctx.base}/dashboard`);
  await page.locator('section[data-section=today-panel]').waitFor();
}

/** 자소서 탭에 시연용 자소서를 넣어 확인한다 (팀이 쓴 글, 절대 규칙 11) */
async function submitCoverLetter(page) {
  await page.locator('textarea#cover-letter-text').fill(readFileSync(join(HERE, 'cover-letter.txt'), 'utf8').trim());
  await page.locator('[data-input=consent]').check();
  await page.locator('[data-action=submit]', { hasText: '확인하기' }).click();
}

/** 확인 결과: 모든 문장에 근거 라벨, 예상 질문 1개 이상 */
async function expectCoverLetterResult(page) {
  await page.locator('[data-state=done]').waitFor({ timeout: 90_000 });
  const sentences = page.locator('ol[aria-label="자소서 문장"] > li[data-sentence]');
  await sentences.first().waitFor();
  const marks = await sentences.locator('[data-kind]').count();
  if (marks < (await sentences.count())) throw new Error('근거 라벨이 없는 자소서 문장이 있다');
  await page.locator('[data-section=questions] [data-question]').first().waitFor();
}

// ── WP-14 시연 (--demo) ──

/** 시간이 다 됐을 때 Playwright에 0(=무한)을 넘기지 않는다 */
const leftMs = (deadline) => Math.max(1, deadline - Date.now());

/** 분석 상세를 열고 그 응답에서 프로젝트 ID를 읽는다 (장면 5가 면접 준비 화면으로 간다) */
async function openAnalysisProject(page, ctx, id) {
  const loaded = page.waitForResponse((r) => r.ok() && r.request().method() === 'GET' && new URL(r.url()).pathname === `/api/analyses/${id}`);
  await page.goto(`${ctx.base}/analyses/${id}`);
  const body = await (await loaded).json().catch(() => null);
  return body?.project?.id ?? null;
}

/** 장면 2 시연 (AC6): 시연 계정으로 로그인해 --url을 현장 분석하고, --wait초 안에 안 끝나거나 요청이 실패하면 사전 분석으로 넘어간다 */
async function analyzeUrlOrFallback(page, ctx) {
  await login(page, ctx, ctx.account);
  const deadline = Date.now() + ctx.waitSec * 1000;
  let why;
  try {
    // 요청 단계도 --wait 기한 안에서 한다 (한도로 버튼이 꺼져 있으면 30초를 기다리지 않고 이유를 밝힌다)
    const within = () => ({ timeout: leftMs(deadline) });
    await page.goto(`${ctx.base}/analyses/new`, within());
    await page.locator('input[name=source][value=URL]').check(within());
    await page.locator('input[name=sourceUrl]').fill(ctx.url, within());
    await page.locator('input[name=consent]').check(within());
    const submit = page.getByRole('button', { name: '분석 요청' });
    await submit.waitFor(within());
    if (await submit.isDisabled()) {
      const missing = (await page.locator('[data-section=missing]').count()) ? await page.locator('[data-section=missing]').first().innerText() : '';
      throw new Error(`분석 요청을 보낼 수 없음(${missing.replace(/\s+/g, ' ').trim().slice(0, 80) || '버튼 꺼짐'})`);
    }
    await submit.click(within());
    // 접수되면 상세로 가고, 거절되면(한도·GitHub 오류 등) 요청 화면에 알림이 뜬다
    await page.waitForFunction(() => /\/analyses\/\d+/.test(location.pathname) || document.querySelector('[role=alert]'), null, { timeout: leftMs(deadline) });
    const m = new URL(page.url()).pathname.match(/\/analyses\/(\d+)/);
    if (!m) throw new Error(`분석 요청이 거절됨: ${((await page.locator('[role=alert]').first().textContent()) || '').trim().slice(0, 80)}`);
    ctx.liveAnalysisId = Number(m[1]);
    // 끝남(분석 완료) 또는 실패 안내 중 먼저 오는 것
    await page
      .locator('[data-message=done], [data-message=failed]')
      .first()
      .waitFor({ timeout: leftMs(deadline) });
    if (await page.locator('[data-message=done]').isVisible()) {
      ctx.analysisId = ctx.liveAnalysisId;
      await page.locator('[data-status=badge]', { hasText: '분석 완료' }).first().waitFor();
      return;
    }
    why = `현장 분석 #${ctx.liveAnalysisId}이 실패해`;
  } catch (e) {
    const live = ctx.liveAnalysisId ? ` 현장 분석 #${ctx.liveAnalysisId}이` : '';
    why = Date.now() >= deadline ? `${live} ${ctx.waitSec}초 안에 끝나지 않아`.trim() : `${String(e?.message || e).split('\n')[0]} →`;
  }
  ctx.log(`⏩ ${why} 사전 분석 #${ctx.fallback}로 넘어갑니다`);
  ctx.analysisId = ctx.fallback;
  await page.goto(`${ctx.base}/analyses/${ctx.fallback}`);
  // --fallback이 틀렸거나 시연 계정의 분석이 아니면 여기서 실패한다 (장면 3~5에서 엉뚱하게 터지지 않게)
  await page.locator('[data-status=badge]', { hasText: '분석 완료' }).first().waitFor();
}

/** 장면 5 시연 (AC8): 그 분석의 프로젝트 자소서 탭에서 이전 확인 기록(쓸 거리 찾기·실패·확인 중 제외) 맨 위를 열고, 없으면 새로 확인한다 */
async function coverLetterFromHistory(page, ctx) {
  const projectId = await openAnalysisProject(page, ctx, ctx.analysisId);
  if (projectId == null) throw new Error(`분석 #${ctx.analysisId}의 프로젝트를 찾지 못했다`);
  // 면접 준비 화면은 기본으로 그 프로젝트의 최신 DONE 분석을 연다 → 현장 분석이 아니라 이 분석(사전 분석)의 기록을 보게 analysisId를 준다
  await page.goto(`${ctx.base}/projects/${projectId}/interview?tab=cover-letter&analysisId=${ctx.analysisId}`);
  const items = page.locator('[data-section=history] [data-history-item]');
  await page.locator('[data-section=history] [data-history-item], [data-section=history] :text("아직 확인한 자소서가 없어요")').first().waitFor();
  // 확인(CHECK) 기록만 "· 문장 n개"가 붙는다. 쓸 거리 찾기·실패·확인 중 기록은 결과 문장이 없다
  const checks = items.filter({ hasText: '문장' }).filter({ hasNotText: /실패|확인 중/ });
  if ((await checks.count()) > 0) {
    await checks.first().locator('[data-action=open]').click();
  } else {
    // 처리 중(PENDING) 기록이 있으면 화면이 그것을 이어 열어 입력 폼이 없다 → "새 자소서 확인하기"로 입력 화면부터 연다 (Codex #483)
    const newCheck = page.locator('[data-action=new-check]');
    if (await newCheck.isVisible()) await newCheck.click();
    await submitCoverLetter(page);
  }
  await expectCoverLetterResult(page);
}

/** 장면 6 시연 (AC9): 로그아웃 없이 시연 계정이 든 첫 팀 */
async function myTeamStatus(page, ctx) {
  await page.goto(`${ctx.base}/teams`);
  if (new URL(page.url()).pathname.startsWith('/login')) throw new Error('로그인되어 있지 않다 (장면 2 로그인 실패 여부를 본다)');
  const card = page.locator('a[data-team-card]').first();
  await card.waitFor({ timeout: 15_000 }).catch(() => {
    if (new URL(page.url()).pathname.startsWith('/login')) throw new Error('로그인되어 있지 않다 (장면 2 로그인 실패 여부를 본다)');
    throw new Error('시연 계정이 팀에 없습니다 (O-1b 준비: 시연 계정을 팀에 넣는다)');
  });
  await card.click();
  await teamStatusAndDashboard(page, ctx);
}

/** 장면 7 마무리 (AC10): 바이브노트 자신 분석의 코드 지도에 흐름을 겹치면 단계 배지가 보인다 (WP-5 AC14 G3 19, 실제 LLM 사전 분석에서만) */
const FINALE = {
  no: 7,
  name: '마무리',
  timeoutMs: 60_000,
  run: async (page, ctx) => {
    if (!ctx.finale) {
      ctx.log('     --finale이 없어 건너뜀');
      return;
    }
    await page.goto(`${ctx.base}/analyses/${ctx.finale}/map?tab=structure`);
    // UX-7 AC28 (B4): 기본 보기(공부용 지도)에는 흐름 겹치기가 없어 장면 3처럼 "파일 관계" 보기로 바꾼다
    await page.locator('[data-role=other-views] summary').click(); // UX-7 AC38: 폴더로 보기는 "다른 보기 ▾" 안
    await page.locator('[data-role=other-views] [data-view=graph]').click();
    const overlay = page.locator('[data-e2e=flow-overlay]');
    await overlay.waitFor();
    const flowValue = await overlay.locator('option:not([value=""])').first().getAttribute('value');
    await overlay.selectOption(flowValue);
    await page.waitForURL((url) => url.searchParams.get('flow') === flowValue);
    // 흐름 파일이 지도에 없으면(mock 흐름처럼) 배지가 생길 수 없다 → 30초를 기다리지 않고 이유를 밝힌다
    await page.locator('[data-e2e=step-badge], [data-message=flow-off-map]').first().waitFor({ timeout: 30_000 });
    if (!(await page.locator('[data-e2e=step-badge]').count())) {
      throw new Error(`분석 #${ctx.finale}의 흐름 파일이 코드 지도에 없어 단계 배지가 없다 (mock 흐름이면 정상, 실제 LLM 사전 분석으로 다시 본다)`);
    }
  },
};

/**
 * 모드별 장면 목록 (WP-14 AC4). ci = V-3 장면 1~6 그대로, demo = 장면 2·3·5·6을 시연 동작으로 바꾸고 7 마무리를 더한다.
 * @param {'ci'|'demo'} mode
 */
export function scenesFor(mode, { waitSec = 90 } = {}) {
  if (mode !== 'demo') return SCENES;
  const demo = {
    // 현장 분석 --wait초 + 로그인·사전 분석 열기
    2: { timeoutMs: (waitSec + 120) * 1000, run: analyzeUrlOrFallback },
    // 흐름이 없으면 실제 LLM으로 만들고, 수준 설명도 실제 LLM이 만든다
    3: { timeoutMs: 300_000, run: (page, ctx) => workspaceScene(page, ctx, { reuseFlows: true, levelTimeoutMs: 240_000 }) },
    5: { timeoutMs: 180_000, run: coverLetterFromHistory },
    6: { run: myTeamStatus },
  };
  return [...SCENES.map((s) => (demo[s.no] ? { ...s, ...demo[s.no] } : s)), FINALE];
}

/** --scene n 이 앞 장면에 기대는 상태를 만든다. ci: 3~5 분석 DONE. demo: 3~7 시연 계정 로그인, 3~5는 사전 분석 */
export async function prepare(page, ctx, sceneNo, mode = 'ci') {
  if (mode === 'demo') {
    if (sceneNo >= 3) {
      await login(page, ctx, ctx.account);
      ctx.loggedIn = true; // 자동 시연 장면(plan.mjs ensureLogin)이 다시 로그인하지 않게
    }
    if ([3, 4, 5].includes(sceneNo)) ctx.analysisId = ctx.fallback;
    return;
  }
  if ([3, 4, 5].includes(sceneNo)) await analyzeTeamRepo(page, ctx);
}
