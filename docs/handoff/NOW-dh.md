# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-05 19:52 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-2b-retry-llm-pause

## 현재 기능

**WP-2b 비상 스위치 중 다시 시도 거절** (#383, WP-2 후속, 로드맵 12/06) · 브랜치 `feature/WP-2b-retry-llm-pause` · 범위는 이슈 #383 본문 "결정" 절 · spec 없이 이슈 기준 (`docs/specs/WP-2-deploy-base.md` 8절·AC21·AC23 참고)

## 진행
- ✅ WP-2 PR #384 머지 12/05 19:43 (#358·#293 닫힘, Codex P2 → #386, handoff #385)
- ✅ 첫 커밋 `37d369a`: #383 결정·일정 당김(WP-2b 12/06, WP-3 12/06~12/07, A→B 넘겨주기 12/07, WP-8 12/08) — #384 머지 뒤 push돼 이 브랜치로 옮김

## 바로 다음 할 일
1. 실패 테스트부터: `FlowControllerTest`·`InterviewControllerTest`·`PitchControllerTest`에 `WP2b_비상_스위치면_FAILED_다시_시도는_503_LLM_001이고_retry_count가_그대로` (기존 `WP2_AC21_…` in `AnalysisControllerTest`처럼 `LlmBudget`을 막는 방식 재사용)
2. `FlowService`·`InterviewService`·`PitchService`의 FAILED 다시 시도 접수 맨 앞에 `LlmBudget.available()` → `BusinessException(ErrorCode.LLM_001)`, Swagger `@ApiResponse(503)`·`openapi.json`
3. FE: 세 다시 시도 버튼이 `useAiUsageStore().isPaused()`면 비활성 + `PAUSED_NOTE`, Vitest. 그다음 `/pr-review` (`Roadmap: WP-2b`, `Closes #383`)
4. 이어서 `/spec WP-3` (12/06~12/07)

## 막힌 점 / 결정 필요
- 없음

## 주의
- Python으로 파일을 쓸 때 `newline=''` 필수 (CRLF면 spotless 실패)
- 레인 wp4(WP-4)가 동시에 돈다: 상한 2개라 WP-2b·WP-3는 메인 세션에서 차례로
- 📥 EV-2 v2 점수(B→A) 프롬프트 개선 검토: EV-3(12/15~16)에서. GMS 키 12/09 만료
