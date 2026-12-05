# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-05 19:44 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-2-deploy-base

## 현재 기능

**WP-2 배포 기반** · 브랜치 `feature/WP-2-deploy-base` · **PR #384** (Closes #358·#293) · spec **DONE (PR #384)** · 머지 대기 (사람이 GitHub에서)

## 진행
- ✅ /pr-review 반영·PR #384 CI 초록·**Codex ✅ `86fc439` (P2 1건 → #386)**·완료 표시·`handoff` #385
- ✅ 12-05 결정(결정로그): #383 = 세 다시 시도 접수에도 503 `LLM_001` + FE 버튼 끔 → 새 항목 **WP-2b**(12/06). 일정 당김: WP-3 12/06~12/07, A→B 넘겨주기 12/07, WP-8 12/08 (로드맵·WBS·간트)
- 후속: #382(B), #386(A, 감시 뒤 다시 시도 attempt)

## 바로 다음 할 일
1. 사람이 PR #384를 GitHub에서 머지. 그 전에 develop이 앞서면 `git merge origin/develop` → push → CI 초록
2. 머지 뒤 `/clear` → `/pickup` (#358·#293 닫힘 확인) → **WP-2b**: `feature/WP-2b-retry-llm-pause`, 이슈 #383 본문 "결정" 절대로. 실패 테스트부터 `FlowControllerTest`·`InterviewControllerTest`·`PitchControllerTest`에 `WP2b_…_비상_스위치면_다시_시도는_503_LLM_001이고_retry_count가_그대로`, 각 Service의 다시 시도 접수 맨 앞 `LlmBudget.available()` 확인, FE 세 다시 시도 버튼 `aiUsage.isPaused()`
3. 같은 날 이어서 `/spec WP-3` (12/06~12/07, A→B 넘겨주기 12/07)

## 막힌 점 / 결정 필요
- 없음

## 주의
- Python으로 파일을 쓸 때 `newline=''` 필수 (CRLF면 spotless 실패)
- 레인 wp4(WP-4)가 동시에 돈다: 상한 2개라 WP-2b·WP-3는 메인 세션에서 차례로
- 📥 EV-2 v2 점수(B→A) 프롬프트 개선 검토: EV-3(12/15~16)에서. GMS 키 12/09 만료
