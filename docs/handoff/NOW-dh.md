# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 19:57 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-27b-level-rubric

## 현재 기능

**F-27b v2 프롬프트** (수준 기준표·학습 필드·퀴즈 정답 유일 점검·수준별 mock) · 브랜치 `feature/F-27b-level-rubric` · spec `docs/specs/F-27b-level-rubric.md` APPROVED (12-01) · 로드맵 12/02~12/04, 넘겨주기 A→B 12/04

## 진행
- ✅ AC1~AC14 커밋·push. contract-checker 불일치 0. 산출물(ERD·Schema.sql V21, 06 SC-07 스크린샷, 08, 09 DS-06) adaa317
- ✅ reviewer 지적 6건 확인: 5건 수정 ace93a5(평가 러너 흔한 오해 전달·점검 LlmUnavailableException·quizCheck null·quiz 프롬프트 목록 지시 무시·주석), `QuizCheck` 접두어 판정은 정확해 그대로
- 🔨 **PR #311** 열림 (develop, 헤드 ace93a5). CI 진행 중, Codex `node scripts/codex-review.mjs 311 --request --wait --status` 대기 중

## 바로 다음 할 일
1. Codex 판정: COMPLETE면 NOW에 `Codex ✅ <sha>`. FINDINGS면 지적마다 판단 → 타당하면 실패 테스트부터 `fix(F-27b): … (Codex 리뷰)` → push → 다시 `codex-review.mjs 311 --request --wait --status`(run_in_background). spec·보안 밖 P2는 follow-up 이슈로 이관 후 `--resolve`
2. `gh pr checks 311` 초록 확인 (실패면 `gh run view --log-failed` 요약)
3. CI 초록 + Codex COMPLETE면 `docs(F-27b): 완료 표시 (spec DONE)`: spec 헤더 `DONE (PR #311)`·체크리스트 마지막 칸, `docs/로드맵.md` F-27b 행 끝 = 머지일(일찍 끝났으면 E-2 등 뒤 항목·넘겨주기 12/04 재조정), `docs/산출물/04-WBS.md`·`05-간트차트.md` 같은 행. 그다음 사람이 GitHub에서 머지

## 막힌 점 / 결정 필요
- 없음

## 주의
- 공통 파일 3개(application.yml batch-size, V21, openapi.json) → PR 본문에서 @JoonseobKim 멘션(작성함)
- GMS 실호출은 끝(사용자 승인 12-01, dev DS-02-01만). 더 부르지 않는다. eval 금지
- 평가 러너 `LevelJudge` 입력은 바꾸지 않는다(AC11)
- 이번 주 A 항목 6개(F-27b·E-2·T-1·I-1b·I-2·K-2). 12/08 중간 점검
