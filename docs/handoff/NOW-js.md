# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-08 09:10 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-7b-seed-cards

## 현재 기능

**WP-7b 마지막 PR** (`feature/WP-7b-seed-cards`) — ✅ AC37 · ✅ AC32·AC33 → `/pr-review` 진행 중 (리뷰 반영, 커밋 전) · spec `docs/specs/WP-7-learning-loop.md` 2절 [나중]

## 진행
- ✅ develop 합치기 af1a8f4 (datasets.json DS-05 내 것·DS-06 develop 것, 09 변경 이력 두 행)
- ✅ contract-checker 코드 불일치 0 → spec 3절 보완(errorCode·목록 API·CONCEPT_006)
- ✅ reviewer 반드시 1: 탈퇴 때 `SelfExplanationService.removeAllOf`(mapper `deleteAllOf`) → `UserWithdrawalService.withdraw`, 테스트 `UserWithdrawalServiceTest`·`SelfExplanationTest#WP7_AC32_탈퇴하면_*`
- ✅ 권장 반영(미커밋): softDelete가 PENDING이면 결과 없는 DONE(`SelfExplanationMapper.xml`, `#WP7_AC32_실행기가_집기_전에_지운_*`), `SelfExplainPanel` compact는 오늘 쓴 것만·첫 조회 실패 시 PENDING 폴링·폴링 오류 1회 재시도(Vitest 2개 green), 한도 테스트 자정 고정, conventions CONCEPT_004~006, DS-06 오타·09 self_explain, spec 9절 2줄
- ✅ jpa reference → 이슈 #429
- ui-verifier: 로그인 점검 계정으로 `.harness/auth.json` 다시 만듦(uicheck-js@example.com, 로컬 DB). BE :8080이 옛 코드라 새 API 404 → 사용자 승인으로 재시작 예정

## 바로 다음 할 일
1. verifier(`verify.mjs all`) 끝나면 `cd backend && ./gradlew test --tests "*SelfExplanation*" --tests "*UserWithdrawalServiceTest"` green 확인 → `fix(WP-7b): 리뷰 반영 (탈퇴 시 설명 삭제·지운 PENDING·오늘 복습 지난 제안)` 커밋
2. BE 재시작(pid 17506 bootRun 종료 → local 프로필 백그라운드) → 오늘 복습 카드 만들기(planDate 오늘) → ui-verifier 스크린샷 → `docs/산출물/screens/SC-10·SC-40` 복사·06 화면 설계서
3. 완료 표시 커밋(spec DONE·로드맵 WP-7b 끝 12/08·WBS·간트·결정로그) → `.harness/pr-WP-7b-3.md`(Roadmap: WP-7b, Closes #412, @whans1996 공통 변경) → 사용자 확인 후 push·PR

## 막힌 점 / 결정 필요
- 없음

## 주의
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다
- 실제 LLM 호출 금지(mock만)
- 레인 `final-v1` detached
