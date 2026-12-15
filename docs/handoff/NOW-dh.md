# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-15 20:37 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/NU-1c-app-shell

## 현재 기능

NU-1c 새 UI "물음길" ③ 앱 셸 · spec `docs/specs/NU-1-new-ui-question-path.md` (APPROVED) AC-C1~C5 + AC-G · 브랜치 `feature/NU-1c-app-shell` (develop 521d5d7 기준, NU-1a #518 머지됨) · Opus/high · 다음 `/clear` 뒤 `/implement NU-1c`

## 진행

- [x] NU-1a PR #518 머지 (12-15 20:35 KST, 로드맵 끝 날짜 일치)
- [x] 레인 ② `nu-1b` (`feature/NU-1b-motion-parts`, FE :5174) 세션 띄움 — NU-1b는 그 세션의 NOW `NOW-dh.nu-1b.md`
- [ ] NU-1c: C2~C5 먼저, C1(QLogo 24px·파비콘)은 NU-1b 머지 뒤 `git merge origin/develop` 하고

## 바로 다음 할 일

1. `/implement NU-1c`: 시안 보드 Q-Rules 06(캔버스 slug 149d4dc1-…, artifacts `read_file project/Q-Rules.dc.html` 맨 아래 구현 메모) 읽기
2. AC-C2 red: `src/components/shell/__tests__/AppSidebar.spec.js` — 224px·접기 `aria-expanded`·64px 레일 `aria-label`·`localStorage` `vibenote.sidebar`·저장값 없으면 `/analyses/:id`만 접힘·지금 위치 `aria-current` + evidence 막대. 대상 `layouts/AppShell.vue`·`components/shell/AppSidebar.vue`
3. AC-C3 `AppBottomTabs` 44px·위쪽 막대, AC-C4 `ThemeToggle` 모양만(`index.html`·`useTheme.js` 손대지 않음, `node --test scripts/test/deploy.test.mjs`), AC-C5 `layouts/AdminLayout.vue`
4. AC-G: `node scripts/demo.mjs --ci`(BE local,demo), ui-verifier 라이트·다크 × 1280·390, 스크린샷 PR에

## 막힌 점 · 주의

- `components/motion/*`·`composables/useInView.js`·`usePointerTilt.js`는 레인 ② NU-1b 몫 — 메인에서 만들지 않는다 (같은 파일 충돌)
- 레인 세션의 작업 트리·NOW는 고치지 않는다. 공통 셸 파일이라 PR에서 @JoonseobKim 멘션
