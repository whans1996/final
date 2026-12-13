# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-14 00:31 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/UC-5-analysis-ux

## 현재 기능
UC 묶음 PR 단계 (사용자 지시 "가능한 이슈 전부 머지 전까지"). 머지 대기 PR(Codex COMPLETE): UC-1 #495 · UC-6 #496 · UC-4 #497 · UC-7 #498(UC-6 먼저). **UC-5 #499** Codex 지적 3건 고침(fd1bd53) + 불안정 테스트 고침(c34d908), push·재리뷰 진행 중. **UC-9** #492 `feature/UC-9-common-ui`에 U3 커밋(71a23ed).

## 진행 상태
- [x] UC-5 Codex P2 3건: 지도 선택 변경 → 숨긴 파일 탭 `selectionVersion`으로 다시 부름, ReviewPlanView pagehide 때 화면에서도 지우고 pageshow(persisted) 재조회, InterviewAnswerBox 초안 JSON에 followUp 맥락
- [x] UC-5 Codex 2차 P2 2건(숨긴 지도에 파일 탭 넣기·빼기, 흐름 만들기·지우기 전달): `AnalysisStructureTab` `dataVersion` prop + 상세 `mapDataVersion`, 테스트 추가
- [x] UC-5 Codex 3차 P2 2건: 숨긴 묻기 탭 새 대화는 pendingQaConversation으로 미뤄 묻기 탭을 열 때 연다(+ 파일 탭 넣기 뒤 select·지도 select-flow도 activeTab일 때만), 읽기 전용 면접 질문은 떠나기 경고 제외 (214cf2e)
- [x] UC-5 Codex 4차(지도에서 만든 흐름 → 흐름 탭): 일반화 — `invalidateOtherTabs(source)`가 선별·흐름 변경 때 숨긴 의존 탭(files·flows·concepts·changes)을 visitedTabs에서 지움, 지도는 mapDataVersion (1c03dae, 결정로그 12-14)
- [ ] UC-5 push + Codex 5차 재리뷰 (5회 한도. 또 같은 주제면 사용자에게 보고)
- [x] UC-9 U3: `composables/useConfirmDialog.js` askConfirm + `components/common/ConfirmHost.vue`(App.vue), 9곳 교체
- [ ] UC-9 spec 초안 scratchpad `UC-9-common-ui.md`(1.1절 기본값·AC1~AC18) → `docs/specs/UC-9-common-ui.md`로 복사해 커밋
- [x] 위치 조사 끝 (U5 합쇼체 239줄/85파일, 깨질 테스트 다수)

## 바로 다음 할 일
1. UC-5 push·Codex 결과 확인 (COMPLETE면 끝, FINDINGS면 테스트부터)
2. `git switch feature/UC-9-common-ui` → spec 복사 커밋 → U1 `BaseTabs.vue` TabsList `overflow-y-hidden`, U2 `layouts/GuestShell.vue:42,49,65` sm→lg, U8 셸 아이콘 `size-11 sm:size-9`·`BaseButton.vue:31` sm `min-h-11 sm:h-8`·CodeBlock 복사 focus-visible, U12 `AppSidebar.vue` title·구분선, U13 `LandingTopBar.vue`
3. 이어서 U4 `utils/dateFormat.js`, U6·U11·U14, U7, U9·U18·U19·C4, U10, B5(BE `PostService.getDetail` 작성자 제외), U5 마지막

## 막힌 점
- 없음

## 주의
- pre-push 중에는 브랜치를 바꾸지 않는다(작업 트리로 테스트). 커밋 거부 뒤 switch하면 스테이징이 따라온다
- BE dev는 `local,demo` 프로필. BE 검증·push는 `GRADLE_OPTS=-Dorg.gradle.workers.max=2`
