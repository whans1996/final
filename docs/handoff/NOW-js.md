# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 08:54 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-12b-shell

## 현재 기능

**WP-12b 셸·화면 개편** · 브랜치 `feature/WP-12b-shell` · spec `docs/specs/WP-12b-shell.md` **APPROVED** (12-05) · 로드맵 **12/06~12/08** · Opus/high
(WP-12a는 PR #390 머지 ✅. EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ AC1~AC7 랜딩 (필수): `LandingHero` 두 칸·배지/아이콘 줄 제거, `LandingHeroTour.vue`(자동 투어·멈춤·`data-tour-step/state`·`?motion=off`), `LandingSupportedStacks.vue` + `utils/supportedStacks.js`, GSAP·`useLandingMotion`·`data-reveal`·`settled` 제거, `uiBans` gsap 금지
- 지원 스택 상수는 BE 분석기 기준(정본): "그 밖 언어 요약만"이 아니라 설정·SQL·MD만 요약, Python 등은 읽지 않음 → PR 본문에 적기
- ✅ AC8 메뉴 3묶음: `NAV_GROUPS` home·code·learn·together, 개념 카드 order 5→36, 사이드바·드로어 제목 없는 첫 묶음 (A 파일 route group 한 단어, A 테스트 InterviewHomeView·ProjectListView spec 그룹 키)
- ✅ AC13·AC16 `router/navigation.js`(scrollBehavior·조각 로드 실패 10초 반복 방지)·`ChunkReloadNotice`(App.vue 셸 밖) / ✅ AC17 Caddyfile `/assets/*` 1년 캐시(파일 있을 때만)·SPA no-cache, caddy:2 컨테이너 curl -I 확인
- **필수 AC 전부 끝** / 나머지(AC9~12·14·15·18~30)는 나중

## 바로 다음 할 일
1. 랜딩·셸 ui-verifier(데스크톱·375·다크, `/?motion=off`, 투어 한 바퀴·일시정지, 메뉴 3묶음)
2. 화면 설계서 SC-01(156행 GSAP 연출 → 투어)·2-1절 메뉴 3묶음 고치기
3. 나중 AC 순서: AC9~AC12 명령창·`?` → AC14·AC15 → AC18~AC24 → AC25~AC30 OG(BE)

## 막힌 점 / 결정 필요
- AC17 spec은 `scripts/test/deploy.test.mjs`(A·하네스 영역)에 캐시 헤더 검사를 더하라고 하지만, 하네스는 김동환이 고친다는 결정이 있어 보류. 사용자에게 확인

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- verify all: BE `ProdProfileApiTest` AC2가 이 PC에서만 실패 (A 테스트 환경 의존)
- A 파일·공통(`SecurityConfig`·Caddyfile·compose·route) 변경 → PR에서 @whans1996
- 산출물: 06 화면설계서 SC-01 156행 GSAP 연출 설명을 투어로 바꾸기(아직 안 함)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
