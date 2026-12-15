# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-15 22:21 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/NU-1c-app-shell

## 현재 기능

NU-1c 새 UI "물음길" ③ 앱 셸 · spec `docs/specs/NU-1-new-ui-question-path.md` (APPROVED) AC-C1~C5 + AC-G · 브랜치 `feature/NU-1c-app-shell` · Opus/high

## 진행

- [x] AC-C2 옆 메뉴 224px·64px 레일·`aria-current` + 왼쪽 evidence 막대(`aria-[current=page]:shadow-[inset_3px…]`)·저장값 없으면 `analysis-detail`만 접힘 (`sidebarState.js` `useSidebarState(defaultGetter)`)
- [x] AC-C3 하단 탭 위쪽 막대·`min-h-11`, C4 `ThemeToggle` 모양만(deploy.test 통과), C5 `AdminLayout` custom `isActive`, C1 일부 로고 묶음 `a[data-logo]`·워드마크·`favicon.svg`·`.ico`(32·16)
- [x] reviewer 반영: 워드마크 18px(`text-[1.125rem]`), 헤더 아이콘 버튼 모두 .q-ib(🔍·알림 종·테마), AdminLayout 주석, 경로 이동 테스트, 로드맵 메모
- [x] ui-verifier 반영: 1280×800에서 접기 버튼이 화면 밖 → 펼친 lg에서 nav만 `lg:overflow-y-auto`·버튼 영역 `shrink-0`, 높이 800 미만은 아이콘 모드도 스크롤, 링크 h-9 (fit.cjs로 1280×800·1366×768·800×700 확인)
- [x] AC-G1 demo `--ci` 6장면 통과, AC-G2 16조합 콘솔·요청·가로 스크롤 0, 스크린샷 `docs/산출물/screens/nu-1c/`
- [ ] AC-C1 헤더 로고 SVG = NU-1b `components/motion/QLogo.vue` 머지 뒤 `AppHeader.vue` `a[data-logo]` 맨 앞에 `<QLogo :size="24" decorative />` (색은 `colorClass` prop)

## 바로 다음 할 일

1. PR #521 열림 · head fa1ee8e CI 초록(E2E 포함) · Codex COMPLETE. 남은 것은 C1 헤더 QLogo뿐
2. NU-1b PR #523 머지(사람) 확인: `git fetch && git log origin/develop --oneline -3`. 머지됐으면 `git merge origin/develop` → QLogo 24px 넣고 `AppHeader.spec.js` NU1c AC-C1에 svg 검사 추가
3. 그다음 `/pr-review` 10단계 완료 표시(spec 체크·로드맵 끝 날짜·WBS·간트) → push → Codex 재리뷰 COMPLETE → 사람이 머지. QLogo 넣은 뒤 `favicon.spec.js` 경로 상수를 QLogo 경로와 비교하게 바꾸고(reviewer 권장 2), 24px·파비콘 "2." 판단을 사람에게 받는다

## 막힌 점 · 주의

- 파비콘 32·16을 그려 보니 "2."로 읽힌다 (spec 1.1절 5 위험). spec대로 모양은 두고 획만 14→18. 헤더 24px도 QLogo 뒤 사람 판단 필요 — PR 본문에 적기
- `components/motion/*`는 레인 ② NU-1b 몫 — 메인에서 만들지 않는다. 공통 셸 파일이라 PR에서 @JoonseobKim 멘션
