# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-03 21:21 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/EV-3-v3-eval

## 현재 기능

**EV-3 v3 재평가** · 브랜치 `feature/EV-3-v3-eval` · spec `docs/specs/EV-3-v3-eval.md` **APPROVED** · 진행 AC2(동결 전 앞당김) · 로드맵 EV-3 12/15~12/16 · Opus/medium

## 진행
- ✅ #343 PR #345 머지(12/03). develop 병합(9c51948, NOW 충돌은 이 브랜치 쪽으로)
- ✅ #243: AM-1 뒤에 켜야 해서 보류. 묶을지 김동환에게 댓글(12-03), 답 없으면 12/12 `feature/issue-243-follow-system`
- 🟡 AC2 Gemini 재채점 실행 중 (김동환 키 동의·사용자 승인 12-03, prompt-evaluator 백그라운드): v1 `ev1r-e3-20261203` → 뺀 수 검사 → v2 `ev2-e3-20261203` `-Pbaseline`

## 바로 다음 할 일
1. 재채점 결과 확인: 두 폴더 `summary.md` 존재, 뺀 수 10% 이하. 끊겼으면 같은 명령을 다시 실행 (spec AC2 행)
2. AC3: v2 `summary.md`로 H1·H2·H3 판정을 `docs/산출물/08-외부API-생성형AI-활용.md`에 개수·비율로 적는다
3. 프롬프트 수정(AC4~)은 12/14 동결 뒤. #243은 AM-1 머지 뒤

## 막힌 점 / 결정 필요
- 없음 (새 GMS 키는 12/15 확인)

## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출은 사용자 승인 뒤에만. Gradle 한 번에 하나(재채점 도는 동안 BE 테스트 금지). stash pop 금지
