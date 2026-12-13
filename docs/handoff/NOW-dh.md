# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-14 01:19 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/UC-9-common-ui

## 현재 기능

UC-9 공통 UI·일관성 (#492) · `feature/UC-9-common-ui` · spec `docs/specs/UC-9-common-ui.md` (APPROVED, 1.1절 기본값)

## 진행

- [x] UC-1 #495 · UC-4 #497 · UC-6 #496 · UC-7 #498 · UC-5 #499: 모두 CI 초록 + Codex COMPLETE + 완료 커밋. 머지만 남음 (#496을 #498보다 먼저)
- [x] UC-9 spec 커밋, origin/feature/UC-5-analysis-ux 병합 (UC-5 BaseTabs·useLeaveGuard 위에서 작업)
- [x] U3 window.confirm → `askConfirm` + `ConfirmHost`(App.vue) (71a23ed)
- [x] U1·U2·U8·U12·U13 셸·공통 부품 (6dd9f2f, `src/__tests__/uc9CommonUi.spec.js`)
- [x] U4 dateFormat (8b87072) · U6 loading-label (8721543) · U11·U14 (4d61d37) · U7 FilterTabs (96d5475, 결정로그) · U9·U18·U19·C4 (faa4def)
- [x] U10 useDebouncedSearch (4490c84) · B5 BE 본인 조회 제외 + FE sessionStorage (3940cb2, openapi 설명) · U5 해요체 (c4cb54c~146945e, 5개로 나눔: 커밋 hook 명령줄 길이 제한)
- [ ] 06 화면설계서·결정로그, verify fe/be, ui-verifier, PR(Roadmap: UC-9, Closes #492, @JoonseobKim), Codex, 완료 커밋

## 바로 다음 할 일

`docs/산출물/06-화면설계서.md`에 UC-9 공통 규칙(날짜 형식·해요체·FilterTabs·터치 44px·검색 0.3초) 한 절 추가, 결정로그 U5 범위 한 줄 → `node scripts/verify.mjs fe` + `be` → ui-verifier(375·768·1280: 비회원 헤더, 사이드바, 랜딩, 커뮤니티 검색, 학습 달력 빈 상태) → push → PR(Roadmap: UC-9, Closes #492, @JoonseobKim) → Codex → 완료 커밋. 하네스 이슈: `verify.mjs --staged`가 파일 186개에서 Windows 명령줄 길이 초과 → follow-up 이슈로.

## 막힌 점

없음. UC-2·UC-3은 EV-3 대기, UC-8은 UC-6 머지 대기.

## 주의

- push 중에는 브랜치를 바꾸지 않는다 (pre-push가 작업 트리로 검증). NOW는 push 전에 커밋한다
- BE dev 서버는 `local,demo` 프로필 (로컬 DB에 demo 시드가 적용됨)
- B 영역 파일(공통·커뮤니티)을 바꾸므로 PR에 @JoonseobKim 멘션
