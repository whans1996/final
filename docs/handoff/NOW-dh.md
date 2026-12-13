# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-14 00:41 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/UC-9-common-ui

## 현재 기능

UC-9 공통 UI·일관성 (#492) · `feature/UC-9-common-ui` · spec `docs/specs/UC-9-common-ui.md` (APPROVED, 1.1절 기본값)

## 진행

- [x] UC-1 #495 · UC-4 #497 · UC-6 #496 · UC-7 #498 · UC-5 #499: 모두 CI 초록 + Codex COMPLETE + 완료 커밋. 머지만 남음 (#496을 #498보다 먼저)
- [x] UC-9 spec 커밋, origin/feature/UC-5-analysis-ux 병합 (UC-5 BaseTabs·useLeaveGuard 위에서 작업)
- [x] U3 window.confirm → `askConfirm` + `ConfirmHost`(App.vue) (71a23ed)
- [x] U1·U2·U8·U12·U13 셸·공통 부품 (6dd9f2f, `src/__tests__/uc9CommonUi.spec.js`)
- [ ] U4 `utils/dateFormat.js` (YYYY.MM.DD·날짜시각·M월 D일 통일, 탐색 결과는 spec 1.1절 U4 목록)
- [ ] U6·U11·U14 → U7 → U9·U18·U19·C4 → U10 `useDebouncedSearch` → B5(BE PostService 본인 조회 제외 + FE 본 글 sessionStorage) → U5 존댓말(마지막, `politeness.spec.js`)
- [ ] 06 화면설계서·결정로그, verify fe/be, ui-verifier, PR(Roadmap: UC-9, Closes #492, @JoonseobKim), Codex, 완료 커밋

## 바로 다음 할 일

`frontend/src/utils/dateFormat.js`에 `formatDate(v)`(YYYY.MM.DD)·`formatDateTime(v)`(YYYY.MM.DD HH:mm)·`formatMonthDay(v)`(M월 D일)를 만들고 테스트(`utils/__tests__/dateFormat.spec.js`, 이름 "UC-9 AC4") 먼저. 그다음 AnalysisListView:65·UserProfileView:37·PublicAnalysisRow:23·AnalysisShareLinks:44·ConceptReviews:231·AdminConceptTable:14·AnalysisChangesTab:69·teamLabels.js:49/54·boardTypes.js:37·AdminSignupInvitesView:56·JobMapPanel:200·CodeQaThreadList:37·InterviewTab:80 등을 바꾼다.

## 막힌 점

없음. UC-2·UC-3은 EV-3 대기, UC-8은 UC-6 머지 대기.

## 주의

- push 중에는 브랜치를 바꾸지 않는다 (pre-push가 작업 트리로 검증). NOW는 push 전에 커밋한다
- BE dev 서버는 `local,demo` 프로필 (로컬 DB에 demo 시드가 적용됨)
- B 영역 파일(공통·커뮤니티)을 바꾸므로 PR에 @JoonseobKim 멘션
