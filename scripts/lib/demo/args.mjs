// scripts/demo.mjs 인자 (V-3 AC4·AC15, WP-14 AC1~AC3). 화면을 열지 않는 순수 함수라 하네스 테스트가 그대로 부른다.
//   --ci            headless로 장면 1~6을 검사 (V-3)
//   --demo          화면을 보이며 장면마다 PageDown을 기다리는 시연 (WP-14). 장면 7 = 마무리
//   --scene <n>     장면 하나만 (앞 장면이 만드는 상태는 준비 단계로 만든다). --ci 1~6, --demo 1~7
//   --base <url>    FE 주소 (기본: 이 작업 트리의 FE 포트, 메인 5173)
//   --api <url>     BE 주소 (기본: 이 작업 트리의 BE 포트, 메인 8080)
// --demo 전용 (docs/specs/WP-14-demo-mode.md 1.1절):
//   --url <GitHub 저장소 주소>   장면 2에서 현장 분석할 저장소 (필수)
//   --fallback <분석 ID>         --wait초 안에 끝나지 않으면 넘어갈 같은 저장소의 사전 분석 (필수)
//   --finale <분석 ID>           마무리 장면의 바이브노트 자신 분석 (없으면 마무리를 건너뜀)
//   --wait <초>                  장면 2 현장 분석을 기다리는 시간 (10~600, 기본 90 = 확장 계획 1.4절 가안)
//   --slow <ms>                  동작 사이 늦춤 (Playwright slowMo, 0~2000, 기본 300)
//   --record                     화면을 .harness/demo/<시각>/에 webm으로 녹화
//   --auto                       장면 사이 PageDown을 기다리지 않는다 (백업 영상·점검용)
//   --human                      실제 사용처럼: 커서 이동·한 자씩 입력·메뉴로 이동·장면별 시간 예산 (DM-1). --wait는 분석 진행 화면을 보이는 초(기본 10), --slow 기본 0
//   --plan loop|classic          --human 대본. loop(기본) = 학습 루프 8장면(UX-18 새 화면), classic = UX-17 화면의 원래 6장면
//   --answer voice|text          loop 장면 7의 답. voice(기본) = 발표자가 말하고 PageDown, text = 준비한 글로 (리허설·마이크가 없을 때)
//   --picks 2,1,1                loop 장면 6에서 문항마다 고를 선택지 번호 (다시 풀기 전 화면의 번호, 1부터). 없으면 1번. 다 맞혀야 "길 완성"이 뜬다
// 시연 계정은 환경변수 DEMO_EMAIL·DEMO_PASSWORD (비밀번호를 셸 기록에 남기지 않는다)

const DEMO_ONLY = ['--url', '--fallback', '--finale', '--wait', '--slow', '--record', '--auto', '--human', '--plan', '--answer', '--picks'];
const CHOICES = { '--plan': ['loop', 'classic'], '--answer': ['voice', 'text'] };
const GITHUB_REPO = /^https?:\/\/(www\.)?github\.com\/[^/\s]+\/[^/\s]+/;
const positiveInt = (v) => (/^\d+$/.test(String(v ?? '')) && Number(v) > 0 ? Number(v) : null);

/**
 * @returns {{ mode: 'ci'|'demo'|null, scene: number|null, base: string, api: string, help: boolean, error: string|null,
 *   url: string|null, fallback: number|null, finale: number|null, waitSec: number, slowMo: number, record: boolean, auto: boolean, human: boolean, plan: 'loop'|'classic', answer: 'voice'|'text', picks: number[]|null, progressSec: number }}
 */
export function parseDemoArgs(argv, ports = { fe: 5173, be: 8080 }) {
  const out = {
    mode: null,
    scene: null,
    base: `http://localhost:${ports.fe}`,
    api: `http://localhost:${ports.be}`,
    help: false,
    error: null,
    url: null,
    fallback: null,
    finale: null,
    waitSec: 90,
    slowMo: 300,
    record: false,
    auto: false,
    human: false,
    plan: 'loop',
    answer: 'voice',
    picks: null,
    progressSec: 10,
  };
  const fail = (msg) => {
    if (!out.error) out.error = msg;
  };
  const demoFlags = [];
  let sceneRaw = null;
  for (let i = 0; i < argv.length; i++) {
    const [flag, inline] = argv[i].split(/=(.*)/s, 2);
    const value = () => (inline !== undefined ? inline : argv[++i]);
    if (DEMO_ONLY.includes(flag)) demoFlags.push(flag);
    if (flag === '--ci' || flag === '--demo') {
      const mode = flag.slice(2);
      if (out.mode && out.mode !== mode) fail('--ci와 --demo는 함께 쓸 수 없습니다');
      out.mode = mode;
    } else if (flag === '--scene') {
      sceneRaw = value();
    } else if (flag === '--base' || flag === '--api') {
      const v = value();
      if (!/^https?:\/\//.test(v || '')) fail(`${flag}에는 http(s) 주소를 줍니다`);
      else out[flag.slice(2)] = v.replace(/\/+$/, '');
    } else if (flag === '--url') {
      const v = (value() || '').trim();
      if (!GITHUB_REPO.test(v)) fail('--url에는 GitHub 저장소 주소(https://github.com/owner/repo)를 줍니다');
      else out.url = v;
    } else if (flag === '--fallback' || flag === '--finale') {
      const n = positiveInt(value());
      if (n == null) fail(`${flag}에는 분석 ID(양의 정수)를 줍니다`);
      else out[flag.slice(2)] = n;
    } else if (flag === '--wait') {
      const n = Number(value());
      if (!Number.isInteger(n) || n < 10 || n > 600) fail('--wait은 10~600초입니다');
      else out.waitSec = n;
    } else if (flag === '--slow') {
      const n = Number(value());
      if (!Number.isInteger(n) || n < 0 || n > 2000) fail('--slow는 0~2000ms입니다');
      else out.slowMo = n;
    } else if (CHOICES[flag]) {
      const v = value();
      if (!CHOICES[flag].includes(v)) fail(`${flag}은 ${CHOICES[flag].join('·')} 가운데 하나입니다`);
      else out[flag.slice(2)] = v;
    } else if (flag === '--picks') {
      const list = String(value() ?? '').split(',').map(positiveInt);
      if (list.includes(null)) fail('--picks에는 선택지 번호를 쉼표로 줍니다 (예: 2,1,1)');
      else out.picks = list;
    } else if (flag === '--record' || flag === '--auto' || flag === '--human') {
      out[flag.slice(2)] = true;
    } else if (flag === '--help' || flag === '-h') {
      out.help = true;
    } else {
      fail(`알 수 없는 인자: ${argv[i]}`);
    }
  }
  const maxScene = out.mode === 'demo' ? (out.human && out.plan === 'loop' ? 8 : 7) : 6;
  if (sceneRaw != null) {
    const n = Number(sceneRaw);
    if (!Number.isInteger(n) || n < 1 || n > maxScene) fail(`--scene은 1~${maxScene}입니다`);
    else out.scene = n;
  }
  if (!out.human && demoFlags.some((f) => CHOICES[f] || f === '--picks')) fail('--plan·--answer·--picks는 --human(자동 시연)에서만 씁니다');
  if (out.mode === 'ci' && demoFlags.length) fail(`${demoFlags[0]}는 --demo(시연)에서만 씁니다`);
  // DM-1: 사람 동작이 속도를 정하므로 늦춤 기본은 0, --wait는 진행 화면을 보이는 초
  if (out.human) {
    if (!demoFlags.includes('--slow')) out.slowMo = 0;
    if (demoFlags.includes('--wait')) out.progressSec = out.waitSec;
  }
  if (out.mode === 'demo' && !out.help) {
    if (!out.url && !demoFlags.includes('--url')) fail('--demo에는 --url <GitHub 저장소 주소>가 필요합니다');
    if (!out.fallback && !demoFlags.includes('--fallback')) fail('--demo에는 --fallback <사전 분석 ID>가 필요합니다');
  }
  if (!out.mode && !out.help) fail('--ci(검사) 또는 --demo(시연)를 줍니다');
  return out;
}

/** 시연 계정 (WP-14 AC3). 비밀번호는 오류 문구에 넣지 않는다 */
export function demoAccount(env = process.env) {
  const email = (env.DEMO_EMAIL || '').trim();
  const password = env.DEMO_PASSWORD || '';
  if (!email) return { account: null, error: '시연 계정 환경변수 DEMO_EMAIL이 없습니다' };
  if (!password)
    return {
      account: null,
      error: '시연 계정 환경변수 DEMO_PASSWORD가 없습니다',
    };
  return { account: { email, password }, error: null };
}

export const USAGE = `사용법: node scripts/demo.mjs --ci [--scene <1~6>] [--base <FE 주소>] [--api <BE 주소>]
       node scripts/demo.mjs --demo --url <GitHub 저장소> --fallback <사전 분석 ID> [--finale <분석 ID>]
                             [--wait <초>] [--slow <ms>] [--record] [--auto] [--scene <1~7>] [--base …] [--api …]
  --ci   사전 조건: BE를 local,demo 프로필(mock LLM, demo 전용 DB)로, FE dev 서버를 띄운다 (docs/환경설정.md "E2E 스모크")
  --demo 시연 계정은 환경변수 DEMO_EMAIL·DEMO_PASSWORD. 장면마다 브라우저 PageDown(또는 터미널 Enter)으로 시작한다
         장면 2는 --url을 현장 분석하고 --wait초(기본 90) 안에 끝나지 않으면 --fallback 사전 분석으로 넘어간다
         --human을 붙이면 사람처럼 누른다. --plan loop(기본, 학습 루프 8장면)|classic(원래 장면), --answer voice(기본, 말로)|text(준비한 글),
         --picks 2,1,1(확인 문제에서 고를 번호)`;
