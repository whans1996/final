# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 20:05 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-27b-level-rubric

## 현재 기능

**F-27b v2 프롬프트** · 브랜치 `feature/F-27b-level-rubric` · spec DONE (PR #311) · 로드맵 실제 12/01 (계획 12/02~12/04), 넘겨주기 A→B 12/01

## 진행
- ✅ PR #311: CI 초록(2b32507), **Codex ✅ ace93a5** (지적 없음, 재리뷰 1회). reviewer 6건 확인·5건 수정
- ✅ 완료 표시 커밋: spec DONE, `docs/로드맵.md` F-27b 12/01~12/01·넘겨주기 12/01, 04 WBS ✅, 05 간트 done
- 남은 것: **사람이 GitHub에서 PR #311 머지** (머지 직전 상대 PR이 먼저 머지됐으면 `git merge origin/develop` → push → CI 재확인)

## 바로 다음 할 일
1. 머지 뒤 `/pickup` → 다음 항목 E-2 (평가 D·E 기준표 1~5점 LLM 판정·v1/v2 블라인드 쌍 비교 채점기, 12/02~12/08, spec 먼저 `/spec E-2`). 넘겨주기 12/08 A→B
2. B에게 알림: v2 프롬프트가 develop에 들어가면 EV-2(12/12)는 이 develop으로. 평가 러너는 ace93a5부터 흔한 오해를 퀴즈 입력에 넘긴다 (12-01 dev 실행 보고서는 그 전 것)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 공통 파일 3개(application.yml batch-size, V21, openapi.json) → PR 본문에서 @JoonseobKim 멘션(작성함)
- GMS 실호출은 끝(사용자 승인 12-01, dev DS-02-01만). 더 부르지 않는다. eval 금지
- 평가 러너 `LevelJudge` 입력은 바꾸지 않는다(AC11)
- 이번 주 A 항목 6개(F-27b·E-2·T-1·I-1b·I-2·K-2). 12/08 중간 점검
