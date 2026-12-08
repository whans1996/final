// 시연 6장면 (docs/점검/2026-12-04-확장계획.md 1.4절) — V-3 E2E 스모크(--ci)와 WP-14 시연(--demo)이 같은 정의를 쓴다.
// 규칙 (V-3 AC5): 기다림은 화면 조건(요소·속성·글자·분석 DONE)으로만 한다. 고정 시간 기다림 함수는 쓰지 않는다 (scripts/test/demo.test.mjs가 막는다).
// 선택자는 역할·라벨을 먼저, 없으면 화면이 이미 단 data-* 속성을 쓴다.
// CI는 mock LLM이라 장면 2는 URL 대신 DS-09 팀 저장소 ZIP으로 분석한다 (URL 분석과 사전 분석 전환은 WP-14).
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

async function login(page, ctx, { email, password }) {
  await page.goto(`${ctx.base}/login`);
  await page.getByLabel('이메일').fill(email);
  await page.getByLabel('비밀번호').fill(password);
  await page.getByRole('button', { name: '로그인', exact: true }).click();
  await page.waitForURL((url) => !url.pathname.startsWith('/login'));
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

/** @type {Array<{ no: number, name: string, timeoutMs: number, needs?: number[], run: (page, ctx) => Promise<void> }>} */
export const SCENES = [
  {
    no: 1,
    name: '문제',
    timeoutMs: 60_000,
    // 랜딩 히어로의 샘플 코드 지도 투어가 스스로 다음 단계로 넘어간다 (WP-12b). 영역에 마우스·포커스를 두면 멈추므로 건드리지 않는다
    run: async (page, ctx) => {
      await page.goto(`${ctx.base}/`);
      const tour = page.getByRole('region', { name: '샘플 코드 지도 둘러보기' });
      await tour.waitFor();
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
    },
  },
  {
    no: 3,
    needs: [2],
    name: '분석 워크스페이스',
    timeoutMs: 120_000,
    run: async (page, ctx) => {
      // 실행 흐름: API 하나로 흐름을 만들고 재생하면 지금 단계 표시가 다음 단계로 옮겨 간다 (U-1a).
      // mock 흐름 fixture는 DS-02-01 파일을 가리켜 팀 저장소에서는 코드 줄(형광펜 줄)이 없다 → 코드 줄 형광펜은 실제 LLM 시연(WP-14)에서 본다
      await page.goto(`${ctx.base}/analyses/${ctx.analysisId}?tab=flows`);
      await page.locator('input[data-api]').first().check();
      await page.locator('[data-action=request-flows]').click();
      await page.locator('article[data-flow] [data-status=DONE]').first().waitFor({ timeout: 60_000 });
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
      // mock 흐름은 이 저장소에 없는 파일을 가리켜(fileId null) "이 흐름의 파일이 지도에 없어요"가 뜬다. 둘 중 하나면 통과 (Codex #434)
      await page.goto(`${ctx.base}/analyses/${ctx.analysisId}?tab=structure`);
      const overlay = page.locator('[data-e2e=flow-overlay]');
      await overlay.waitFor();
      const flowValue = await overlay.locator('option:not([value=""])').first().getAttribute('value');
      await overlay.selectOption(flowValue);
      await page.waitForURL((url) => url.searchParams.get('flow') === flowValue);
      await page.locator('[data-role=legend]:has-text("굵은 선 = 흐름"), [data-message=flow-off-map]').first().waitFor();

      // 수준 전환 (WP-6 F3): 입문 → 주니어로 바꾸면 같은 파일의 설명 글이 바뀐다. mock은 빨라 "만드는 중"은 요구하지 않는다
      await page.goto(`${ctx.base}/analyses/${ctx.analysisId}?tab=files`);
      const summarySel = '[data-section=file-detail] [data-paragraph=summary] [data-text=paragraph]';
      await page.locator('[data-file-id]').first().click();
      await page.locator(summarySel).first().waitFor();
      const original = (await page.locator(summarySel).first().textContent()).trim();
      const junior = page.locator('button[data-level=JUNIOR]');
      await junior.click();
      // 만들기가 끝나면(방금 만듦 표시 또는 바로 전환) 주니어로 보이게 한다
      await page.locator('button[data-level=JUNIOR][aria-pressed=true], button[data-level=JUNIOR] [data-mark=just-made]').first().waitFor({ timeout: 60_000 });
      if ((await junior.getAttribute('aria-pressed')) !== 'true') await junior.click();
      await page.waitForFunction(
        ([sel, prev]) => {
          const el = document.querySelector(sel);
          const text = el?.textContent.trim();
          return text && text !== prev && !document.querySelector('[data-state=level-pending]');
        },
        [summarySel, original],
        { timeout: 60_000 },
      );
    },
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
      await page.goto(`${ctx.base}/analyses/${ctx.analysisId}?tab=concepts`);
      await page.locator('[data-e2e=concept-lines]').first().click();
      await page.waitForURL((url) => url.searchParams.get('tab') === 'files' && /^\d+(-\d+)?$/.test(url.searchParams.get('lines') || ''));
      await page.locator('[data-section=file-detail] [data-highlighted=true]').first().waitFor();

      // 개념 카드: 분석의 개념 탭에서 카드를 열고, 오늘 복습으로 잡으면 평가 버튼 4개에 다음 날짜가 보인다 (WP-7 P4)
      await page.goto(`${ctx.base}/analyses/${ctx.analysisId}?tab=concepts`);
      const card = page.locator('li[data-concept-item] a[data-concept-id]').first();
      const name = (await card.locator('[data-field=name]').textContent()).trim();
      await card.click();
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
      await page.locator('textarea#cover-letter-text').fill(readFileSync(join(HERE, 'cover-letter.txt'), 'utf8').trim());
      await page.locator('[data-input=consent]').check();
      await page.locator('[data-action=submit]', { hasText: '확인하기' }).click();
      await page.locator('[data-state=done]').waitFor({ timeout: 90_000 });
      const sentences = page.locator('ol[aria-label="자소서 문장"] > li[data-sentence]');
      await sentences.first().waitFor();
      const marks = await sentences.locator('[data-kind]').count();
      if (marks < (await sentences.count())) throw new Error('근거 라벨이 없는 자소서 문장이 있다');
      await page.locator('[data-section=questions] [data-question]').first().waitFor();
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
      await page.locator('[data-action=open-status]').click();
      await page.getByRole('heading', { level: 1, name: '팀 현황' }).waitFor();
      await page.locator('section[data-section=ownership-map]').waitFor();
      await page.locator('[data-member-row] [data-role=me]').waitFor();
      const members = await page.locator('[data-member-row]').count();
      if (members < 2) throw new Error(`팀 멤버 행이 ${members}개`);
      await page.goto(`${ctx.base}/dashboard`);
      await page.locator('section[data-section=today-panel]').waitFor();
    },
  },
];

/** --scene n 이 앞 장면에 기대는 상태를 만든다 (3~5: 분석 DONE, 6·1·2: 없음) */
export async function prepare(page, ctx, sceneNo) {
  if ([3, 4, 5].includes(sceneNo)) await analyzeTeamRepo(page, ctx);
}
