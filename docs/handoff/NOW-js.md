# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 09:26 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-12b-shell

## 현재 기능

**WP-12b 셸·화면 개편** · 브랜치 `feature/WP-12b-shell` · spec `docs/specs/WP-12b-shell.md` **APPROVED** (12-05) · 로드맵 **12/06~12/08** · Opus/high
(WP-12a는 PR #390 머지 ✅. EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ 필수 전부: AC1~AC7 랜딩 투어·지원 스택·GSAP 제거, AC8 메뉴 3묶음, AC13·AC16 `router/navigation.js`·`ChunkReloadNotice`, AC17 Caddy 캐시 헤더
- ✅ ui-verifier 랜딩(1280·375·다크·motion): StepRail 이름 겹침·375 넘침 고침(`max-w-full`). /dashboard 메뉴는 인증 파일 만료로 못 봄
- ✅ AC25~AC30 OG: `common/og/OgController`·`OgPageService`, permitAll `/api/og/**`, `app.public-base-url`, Caddy 봇 판정(가짜 backend로 curl -A 확인), index.html 메타, `public/og-image.png`(`scripts/og-image.mjs`)
- 남은 나중: AC9~AC12 명령창·`?`, AC14·AC15 제목·포커스, AC18~AC24

## 바로 다음 할 일
1. AC9~AC12: `utils/commandItems.js`(navGroups·SEARCH_TARGETS) → `components/shell/CommandPalette.vue`·`HotkeyHelpDialog.vue`·`CommandPaletteButton.vue`, App.vue 셸 밖 마운트, spec `components/shell/__tests__/CommandPalette.spec.js` red부터
2. AC14·AC15 `router/navigation.js`에 제목·`#main` 포커스 + `composables/usePageTitle.js`, 모든 route `meta.title`
3. AC18~AC24 (U5·U7 `/help` SC-35·U13·U19·U20)

## 막힌 점 / 결정 필요
- **push 막힘**: 커밋 `e3cfb12`(OG)까지 로컬에만 있다. pre-push BE 전체 검증에서 `ProdProfileApiTest` AC2가 `~/.vibenote/.env`의 `ADMIN_BOOTSTRAP_EMAIL` 때문에 `ProdProfileGuard`에 막힌다(환경 의존, 변경과 무관). 사람이 그 줄을 빼거나(주석) 다른 방법을 정한 뒤 push
- AC17·AC30 spec의 `scripts/test/deploy.test.mjs`(A·하네스) 검사 추가는 하네스는 김동환이 고친다는 결정 때문에 보류 → 사용자 확인

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- A 파일·공통(`SecurityConfig`·Caddyfile·compose·route) 변경 → PR에서 @whans1996
- 산출물: 06 화면설계서 SC-01 156행 GSAP 연출 설명을 투어로 바꾸기(아직 안 함)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
