# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-09 12:34 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/NT-2-a-notifications

## 현재 기능
NT-2 헤더 알림 A 이벤트 (spec `docs/specs/NT-2-a-notifications.md`) · 브랜치 `feature/NT-2-a-notifications` · **PR #441, Codex ✅ 6c922dc (지적 없음), CI 초록, 완료 표시 커밋 push → 머지 대기**

## 진행 상태
- [x] AC1~AC17 구현·테스트, verifier all·pre-push 전체 통과(6c922dc), contract-checker 0건
- [x] 화면 점검(드롭다운 라이트·다크·모바일, 설정 9종) → `docs/산출물/screens/NT-2-*.png`, 06 화면설계서 반영
- [x] reviewer P3 5건 모두 반영 (`failInterrupted` 한 건씩 REQUIRES_NEW `AnalysisService.failOne` + `learning/InterruptedAnalysisNotificationTest` 포함)
- [x] PR #441 생성, Codex COMPLETE head 6c922dc
- [x] CI 초록 (E2E 포함)
- [x] 완료 표시 커밋 `docs(NT-2): 완료 표시 (spec DONE)`: spec DONE (PR #441)·체크리스트, 로드맵 NT-2 12/09~12/09·WP-11 12/11→12/10, 04-WBS NT-2 ✅·WP-11, 05-간트 rnt2 done 1d·rwp11 12-10

## 바로 다음 할 일
1. push 뒤 `node scripts/codex-review.mjs 441 --status`(문서만 바뀌어 COMPLETE 유지)·`gh pr checks 441` 확인
2. 사람이 GitHub에서 PR #441 머지(develop에 새 커밋이 생겼으면 먼저 `git merge origin/develop` → push → CI 재확인)
3. /clear → /pickup 다음 항목 WP-11 (12/10, `/spec WP-11`)

## 막힌 점
없음

## 주의
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다 (git add는 파일을 골라서)
- 첫 push에서 `StructureAnalyzerTest#AC10_래퍼_호출_곱이_커도_제한_시간_안에_한_간선으로_모은다`가 부하로 5초 초과(재실행 통과). 또 나오면 follow-up 이슈
- 로컬 BE는 `local,demo` 프로필로 띄워야 한다(로컬 DB에 demo 시드) · PR #437(B) 리뷰 요청이 나에게 와 있음
