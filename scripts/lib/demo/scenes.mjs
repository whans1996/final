// 시연 6장면 (docs/점검/2026-12-04-확장계획.md 1.4절) — V-3 E2E 스모크(--ci)와 WP-14 시연(--demo)이 같은 정의를 쓴다.
// 규칙 (V-3 AC5): 기다림은 화면 조건(요소·속성·글자·분석 DONE)으로만 한다. 고정 시간 기다림 함수는 쓰지 않는다 (scripts/test/demo.test.mjs가 막는다).
// 선택자는 역할·라벨을 먼저, 없으면 화면이 이미 단 data-* 속성을 쓴다.
// CI는 mock LLM이라 장면 2는 URL 대신 DS-09 팀 저장소 ZIP으로 분석한다.
// WP-14 시연(--demo, scenesFor('demo')): 장면 2는 URL 현장 분석 → --wait초 안에 안 끝나면 사전 분석으로 넘어가고, 장면 3은 있는 흐름을 쓰고,
// 장면 5는 이전 확인 기록을 열고, 장면 6은 같은 시연 계정으로 팀을 보고, 장면 7 마무리가 바이브노트 자신 분석의 코드 지도 단계 배지를 본다
// (docs/specs/WP-14-demo-mode.md 1.1절).
// UX-16(12-23 시안 화면): 화면 구성이 바뀌어 장면 본문을 새 화면의 순서대로 다시 썼다. 장면 이름·순서는 그대로다.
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
  await page.locator('button[name=source][value=ZIP]').click();
  await page.locator('input[name=file][type=file]').setInputFiles(zip);
  await page.locator('input[name=consent]').check();
  await page.getByRole('button', { name: '분석 요청' }).click();
  await page.waitForURL(/\/analyses\/\d+/);
  ctx.analysisId = Number(new URL(page.url()).pathname.match(/\/analyses\/(\d+)/)[1]);
  // 진행 화면(단계) 또는 이미 끝난 요약 화면. mock은 첫 폴링 전에 끝날 수 있다
  await page.locator('[data-section=progress-steps], [data-message=done]').first().waitFor();
  await page.locator('[data-message=done]').waitFor({ timeout: 170_000 });
}

/** 장면 1 본문: 랜딩에서 지도를 펴 보고 "왜?"를 한 번 더 묻는다 */
async function landingStory(page, ctx) {
  await page.goto(`${ctx.base}/`);
  await page.getByRole('heading', { level: 1 }).waitFor();
  await page.getByRole('button', { name: '지도로 펴 보기' }).click();
  await page.getByRole('button', { name: '왜? 한 번 더' }).click();
  await page.getByRole('button', { name: '처음부터' }).waitFor();
}

/** 장면 3 본문: 지도에서 실행 과정을 재생하고, 파일 설명을 보고, 설명 수준을 바꾼다 */
async function workspaceScene(page, ctx, { levelTimeoutMs }) {
  await page.goto(`${ctx.base}/analyses/${ctx.analysisId}/map`);
  const replay = page.locator('[data-action=replay]');
  await replay.click();
  // 재생 중에는 정상 경로와 실패 경로를 고를 수 있다
  await page.getByRole('button', { name: '실패 경로' }).click();
  await replay.filter({ hasText: '닫기' }).click();
  await replay.filter({ hasText: '실행 과정 재생' }).waitFor();

  // 파일 설명: 입문·주니어는 "바로 보기"를 골라야 해설이 펼쳐진다
  await page.goto(`${ctx.base}/analyses/${ctx.analysisId}/map?tab=files`);
  const showExplain = page.getByRole('button', { name: '바로 보기' });
  await showExplain.or(page.locator('[data-section=file-summary]')).first().waitFor();
  if (await showExplain.count()) await showExplain.first().click();

  // 설명 수준: 요약 화면에서 입문 ↔ 주니어를 바꾼다
  await page.goto(`${ctx.base}/analyses/${ctx.analysisId}`);
  await page.locator('[data-message=done]').waitFor();
  const junior = page.locator('button[data-level="1"]');
  const target = (await junior.getAttribute('aria-pressed')) === 'true' ? page.locator('button[data-level="0"]') : junior;
  await target.click();
  await target.and(page.locator('[aria-pressed=true]')).waitFor({ timeout: levelTimeoutMs });
}

/** 분석 요약 화면: 대표 기능 목록이 그려질 때까지 */
async function analysisHome(page) {
  await page.locator('[data-message=done]').waitFor();
  await page.locator('[data-top-flow]').first().waitFor({ timeout: 120_000 });
}

/**
 * 기능 하나: 대표 기능을 열어 읽기(단계 끝까지) → 확인 문제(모두 골라 채점) → 직접 설명(글을 보내 피드백)까지 간다.
 * 확인 문제 정답 여부는 보지 않는다 (mock 문항, 다음 단계로 넘어가는지만)
 */
async function flowUnitWalk(page) {
  await page.locator('[data-top-flow]').first().click();
  await page.waitForURL(/\/analyses\/\d+\/learn\/\d+/);
  const next = page.locator('[data-action=next]');
  const checkTab = page.locator('[data-tab="1"][aria-current=step]');
  await page.locator('[data-tab="0"][aria-current=step]').waitFor();
  for (let i = 0; i < 20 && !(await checkTab.count()); i++) await next.click({ timeout: 1_000 }).catch(() => {});
  await checkTab.waitFor();
  const result = page.locator('[data-section=check-result]');
  await page.locator('[data-choice]').first().waitFor();
  for (let i = 0; i < 10 && !(await result.count()); i++) {
    await page.locator('[data-choice]').first().click();
    await next.click();
    // 다음 문항(고른 것 없음)이나 채점 결과가 그려질 때까지
    await page.waitForFunction(
      () =>
        document.querySelector('[data-section=check-result]') ||
        (document.querySelector('[data-choice]') && !document.querySelector('[data-choice][aria-pressed=true]')),
    );
  }
  await result.waitFor();
  await page.locator('[data-tab="2"]').click();
  await page.locator('textarea#own').fill('요청이 컨트롤러로 들어오면 서비스가 입력을 검사하고 저장소에 저장한 뒤 결과를 응답으로 돌려준다.');
  await next.click();
  await page.locator('[data-section=flow-explain-result]').waitFor({ timeout: 60_000 });
}

/** 퀴즈: 모든 문항에 답해 제출하고, 해설을 본 뒤 점수 화면까지 */
async function solveQuiz(page, ctx) {
  await page.goto(`${ctx.base}/analyses/${ctx.analysisId}/quiz`);
  const submit = page.locator('[data-action=submit]');
  const explanation = page.locator('[data-part=explanation]');
  const score = page.locator('[data-message=score]');
  await page.locator('[data-choice]').first().waitFor();
  let explained = false;
  for (let i = 0; i < 40 && !(await score.count()); i++) {
    if (await explanation.count()) explained = true;
    else await page.locator('[data-choice]').first().click();
    await submit.click();
  }
  await score.waitFor();
  if (!explained) throw new Error('퀴즈 해설이 보이지 않았다');
}

/** @type {Array<{ no: number, name: string, timeoutMs: number, needs?: number[], run: (page, ctx) => Promise<void> }>} */
export const SCENES = [
  {
    no: 1,
    name: '문제',
    timeoutMs: 60_000,
    run: landingStory,
  },
  {
    no: 2,
    name: '분석 시작',
    timeoutMs: 180_000,
    run: async (page, ctx) => {
      await analyzeTeamRepo(page, ctx);
      await analysisHome(page);
      await flowUnitWalk(page);
    },
  },
  {
    no: 3,
    needs: [2],
    name: '분석 워크스페이스',
    timeoutMs: 120_000,
    run: (page, ctx) => workspaceScene(page, ctx, { levelTimeoutMs: 60_000 }),
  },
  {
    no: 4,
    needs: [2],
    name: '개념 카드·퀴즈',
    timeoutMs: 120_000,
    run: async (page, ctx) => {
      await solveQuiz(page, ctx);

      // 개념 카드: 프로젝트의 "이 코드에 쓰인 개념"에서 카드를 열고, 내 코드 위치 줄로 갔다가 복습에 넣는다
      const projectId = await openAnalysisProject(page, ctx, ctx.analysisId);
      await page.goto(`${ctx.base}/projects/${projectId}`);
      await page.locator('section', { has: page.getByRole('heading', { name: '이 코드에 쓰인 개념' }) }).locator('a[href^="/concepts/"]').first().click();
      await page.waitForURL(/\/concepts\/\d+/);
      const cardUrl = page.url();
      const name = (await page.getByRole('heading', { level: 1 }).textContent()).trim();
      await page.getByRole('link', { name: /내 코드 위치/ }).click();
      await page.locator('[data-highlighted=true]').first().waitFor();
      await page.goto(cardUrl);
      await page.locator('[data-action=add-review-plan]').click();
      await page.getByRole('status').filter({ hasText: '복습' }).first().waitFor();
      await page.goto(`${ctx.base}/review?tab=plans`);
      await page.getByText(name, { exact: false }).first().waitFor();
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
      await page.locator('a[href*="tab=cover-letter"]').first().click();
      await page.waitForURL(/\/projects\/\d+\/interview/);
      await submitCoverLetter(page);
      await expectCoverLetterResult(page);
    },
  },
  {
    no: 6,
    name: '팀·대시보드',
    timeoutMs: 60_000,
    // demo 시드 팀 "스터디메이트"의 팀원(sprout)으로 팀 현황과 오늘 할 일을 본다 (WP-10)
    run: async (page, ctx) => {
      await logout(page, ctx);
      await login(page, ctx, DEMO);
      await page.goto(`${ctx.base}/teams`);
      await page.locator('a[data-team-card]', { hasText: '스터디메이트' }).first().click();
      await teamStatusAndDashboard(page, ctx);
    },
  },
];

/** 장면 6 뒤쪽: 팀 화면에서 팀 현황을 열고 약한 곳·멤버 행을 본 뒤 대시보드 오늘 할 일을 본다 */
async function teamStatusAndDashboard(page, ctx) {
  await page.locator('[data-action=open-status]').click();
  await page.getByRole('heading', { level: 1, name: '팀 현황' }).waitFor();
  await page.locator('section[data-section=ownership-map]').waitFor();
  await page.getByRole('button', { name: '멤버', exact: true }).or(page.getByRole('link', { name: '멤버', exact: true })).first().click();
  await page.locator('[data-member-row] [data-role=me]').waitFor();
  const members = await page.locator('[data-member-row]').count();
  if (members < 2) throw new Error(`팀 멤버 행이 ${members}개`);
  await page.goto(`${ctx.base}/dashboard`);
  await page.locator('section[data-section=today-panel]').waitFor();
}

/** 자소서 화면에 시연용 자소서를 넣어 확인한다 (팀이 쓴 글, 절대 규칙 11) */
async function submitCoverLetter(page) {
  await page.locator('textarea#cover-letter-text').fill(readFileSync(join(HERE, 'cover-letter.txt'), 'utf8').trim());
  await page.locator('[data-input=consent]').check();
  await page.locator('[data-action=submit]', { hasText: '확인하기' }).click();
}

/** 확인 결과: 모든 문장에 근거 라벨, 예상 질문 1개 이상 */
async function expectCoverLetterResult(page) {
  const sentences = page.locator('ol[aria-label="자소서 문장"] > li[data-sentence]');
  await sentences.first().waitFor({ timeout: 90_000 });
  const marks = await sentences.locator('[data-kind]').count();
  if (marks < (await sentences.count())) throw new Error('근거 라벨이 없는 자소서 문장이 있다');
  const make = page.locator('[data-action=request-questions]');
  if (await make.count()) await make.click();
  await page.locator('[data-question]').first().waitFor({ timeout: 90_000 });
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
    await page.locator('button[name=source][value=URL]').click(within());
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
  await page.locator('[data-message=done]').waitFor();
}

/** 장면 5 시연 (AC8): 그 분석의 프로젝트 자소서 화면은 마지막으로 끝난 확인 결과를 연다. 없으면 새로 확인한다 */
async function coverLetterFromHistory(page, ctx) {
  const projectId = await openAnalysisProject(page, ctx, ctx.analysisId);
  if (projectId == null) throw new Error(`분석 #${ctx.analysisId}의 프로젝트를 찾지 못했다`);
  await page.goto(`${ctx.base}/projects/${projectId}/interview?tab=cover-letter&analysisId=${ctx.analysisId}`);
  // 마지막 확인 결과를 불러온 뒤에야 문장 목록이나 입력 칸이 그려진다
  const sentences = page.locator('li[data-sentence]');
  await sentences.or(page.locator('textarea#cover-letter-text')).first().waitFor();
  if (!(await sentences.count())) await submitCoverLetter(page);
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

/** 장면 7 마무리 (AC10): 바이브노트 자신 분석의 코드 지도에서 실행 과정을 재생한다 */
const FINALE = {
  no: 7,
  name: '마무리',
  timeoutMs: 60_000,
  run: async (page, ctx) => {
    if (!ctx.finale) {
      ctx.log('     --finale이 없어 건너뜀');
      return;
    }
    await page.goto(`${ctx.base}/analyses/${ctx.finale}/map`);
    const replay = page.locator('[data-action=replay]');
    await replay.click();
    await replay.filter({ hasText: '닫기' }).waitFor();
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
    3: { timeoutMs: 300_000, run: (page, ctx) => workspaceScene(page, ctx, { levelTimeoutMs: 240_000 }) },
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
