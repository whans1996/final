# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 09:50 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-12b-shell

## 현재 기능

**WP-12b 셸·화면 개편** · 브랜치 `feature/WP-12b-shell` · spec `docs/specs/WP-12b-shell.md` **APPROVED** (12-05) · 로드맵 **12/06~12/08** · Opus/high
(WP-12a는 PR #390 머지 ✅. EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ 필수 전부: AC1~AC7 랜딩 투어·지원 스택·GSAP 제거, AC8 메뉴 3묶음, AC13·AC16 `router/navigation.js`·`ChunkReloadNotice`, AC17 Caddy 캐시 헤더
- ✅ ui-verifier 랜딩(1280·375·다크·motion): StepRail 이름 겹침·375 넘침 고침(`max-w-full`). /dashboard 메뉴는 인증 파일 만료로 못 봄
- ✅ AC25~AC30 OG: `common/og/OgController`·`OgPageService`, permitAll `/api/og/**`, `app.public-base-url`, Caddy 봇 판정(가짜 backend로 curl -A 확인, `deploy.test.mjs` AC17·AC30 검사 추가), index.html 메타, `public/og-image.png`(`scripts/og-image.mjs`)
- ✅ AC9~AC12 명령창·`?` 도움말: `CommandPalette`·`CommandPaletteButton`(AppHeader)·`HotkeyHelpDialog`·`useShellDialogs`·`utils/commandItems`, App.vue 셸 밖 마운트
- ✅ AC14·AC15 탭 제목(모든 route `meta.title`, A route 파일 포함)·`usePageTitle`(개념 카드·글·프로필)·`#main` 포커스
- 남은 나중: AC18~AC24

## 바로 다음 할 일
1. AC18 `views/concept/ConceptDetailView.vue` 돌아가기(`history.state.back` 있으면 "← 돌아가기"+Esc `router.back()`, 없으면 "← 개념 카드 목록")
2. AC19~AC21 `/help`(SC-35 `views/help/HelpView.vue`, route는 공통 파일에 `meta.title: '도움말'`)·`PostWriteView` `board` 쿼리·UserMenu·NavDrawer·LandingFooter 진입점
3. AC22 목록 실패 다시 시도(AnalysisListView A·ConceptListView·PostListView·FeedView), AC23 `BoardTabs`→`BaseTabs`, AC24 375px `HeaderSearch`
4. ui-verifier: 명령창·도움말·탭 제목 (회원 셸은 인증 파일 만료라 비회원)

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- 공통 테스트 `ProdProfileApiTest`: `.env`의 ADMIN_BOOTSTRAP_EMAIL을 빈 값으로 덮음(PC마다 실패하던 것) → PR @whans1996
- A 파일·공통(`SecurityConfig`·Caddyfile·compose·route) 변경 → PR에서 @whans1996
- 산출물: 06 화면설계서 SC-01 156행 GSAP 연출 설명을 투어로 바꾸기(아직 안 함)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
