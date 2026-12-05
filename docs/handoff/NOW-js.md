# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-05 22:37 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-12b-shell

## 현재 기능

**WP-12b 셸·화면 개편** · 브랜치 `feature/WP-12b-shell` · spec `docs/specs/WP-12b-shell.md` **APPROVED** (12-05) · 로드맵 **12/06~12/08** · Opus/high
(WP-12a는 PR #390 머지 ✅. EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ AC1~AC7 랜딩 (필수): `LandingHero` 두 칸·배지/아이콘 줄 제거, `LandingHeroTour.vue`(자동 투어·멈춤·`data-tour-step/state`·`?motion=off`), `LandingSupportedStacks.vue` + `utils/supportedStacks.js`, GSAP·`useLandingMotion`·`data-reveal`·`settled` 제거, `uiBans` gsap 금지
- 지원 스택 상수는 BE 분석기 기준(정본): "그 밖 언어 요약만"이 아니라 설정·SQL·MD만 요약, Python 등은 읽지 않음 → PR 본문에 적기
- 남은 필수: AC8·AC13·AC16·AC17 / 나머지 나중

## 바로 다음 할 일
1. AC8 `utils/navItems.js` `NAV_GROUPS` = `home`·`code`·`learn`·`together` + route `meta.nav.group` (A 파일 analysis·project·interview·dashboard는 한 단어), `AppSidebar`·`NavDrawer` 제목 없는 첫 묶음, `navItems.spec.js` red부터
2. AC13·AC16 `router/navigation.js` (`scrollBehavior`·조각 로드 실패 10초 반복 방지) + `router/__tests__/navigation.spec.js`
3. AC17 `deploy/Caddyfile` 캐시 헤더 + `scripts/test/deploy.test.mjs`
4. 랜딩 ui-verifier(데스크톱·375·다크, `/?motion=off`)는 AC8 뒤 한 번에

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- verify all: BE `ProdProfileApiTest` AC2가 이 PC에서만 실패 (A 테스트 환경 의존)
- A 파일·공통(`SecurityConfig`·Caddyfile·compose·route) 변경 → PR에서 @whans1996
- 산출물: 06 화면설계서 SC-01 156행 GSAP 연출 설명을 투어로 바꾸기(아직 안 함)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
