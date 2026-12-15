# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-15 20:51 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/NU-1c-app-shell

## 현재 기능

NU-1c 새 UI "물음길" ③ 앱 셸 · spec `docs/specs/NU-1-new-ui-question-path.md` (APPROVED) AC-C1~C5 + AC-G · 브랜치 `feature/NU-1c-app-shell` · Opus/high

## 진행

- [x] NU-1a PR #518 머지 (12-15 20:35 KST)
- [x] AC-C2 옆 메뉴 224px·64px 레일·`aria-current` + 왼쪽 evidence 막대(`aria-[current=page]:shadow-[inset_3px…]`)·저장값 없으면 `analysis-detail`만 접힘 (`sidebarState.js` `useSidebarState(defaultGetter)`)
- [x] AC-C3 하단 탭 위쪽 막대·`min-h-11`, AC-C4 `ThemeToggle` 모양만(deploy.test 27 통과), AC-C5 `AdminLayout` RouterLink custom `isActive` → `aria-current`
- [x] AC-C1 일부: 로고 묶음 `a[data-logo]`(회원 `/dashboard`, 비회원 `/`)·워드마크 2줄, `public/favicon.svg`·`favicon.ico`(32·16, playwright로 그림)
- [ ] AC-C1 헤더 로고 SVG = NU-1b `components/motion/QLogo.vue` 머지 뒤 `AppHeader.vue` `a[data-logo]` 맨 앞에 `<QLogo :size="24" />`
- [ ] AC-G1 demo `--ci`, AC-G2 ui-verifier 라이트·다크 × 1280·390

## 바로 다음 할 일

1. FE 전체 테스트(`node scripts/verify.mjs fe`) 초록이면 커밋 `feat(NU-1c): 옆 메뉴·하단 탭·관리자 메뉴 지금 위치 막대, 로고 묶음·파비콘 (AC-C1 일부·C2~C5)` → push
2. NU-1b(레인 `nu-1b`) 머지 확인: `git fetch && git log origin/develop --oneline -3`. 머지됐으면 `git merge origin/develop` → QLogo 24px 넣고 `AppHeader.spec.js` NU1c AC-C1에 svg 검사 추가
3. AC-G: BE `local,demo` + FE dev → `node scripts/demo.mjs --ci`, ui-verifier 스크린샷 → `/pr-review`

## 막힌 점 · 주의

- 파비콘 32·16을 그려 보니 "2."로 읽힌다 (spec 1.1절 5 위험). spec대로 모양은 두고 획만 14→18. 헤더 24px도 QLogo 뒤 사람 판단 필요 — PR 본문에 적기
- `components/motion/*`는 레인 ② NU-1b 몫 — 메인에서 만들지 않는다. 공통 셸 파일이라 PR에서 @JoonseobKim 멘션
