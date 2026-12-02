# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-02 17:55 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/EV-1r-v1-regrade

## 현재 기능

**EV-1r·EV-2 완료 → docs PR** · 브랜치 `feature/EV-1r-v1-regrade` · 로드맵 EV-1r·EV-2 12/02 완료, EV-3 12/15~12/16 추가 · 08 1.3절 "4차 프롬프트 평가"

## 진행

- ✅ GMS(김준섭 키, 잔여 약 400, 12-09 만료): v2 9개 `.harness/prompt-eval/ev2-20261202/`, v1 8개 `ev1r-20261202/` (`5b96f367` worktree `../final-v1`, DS-02-10 제외)
- ✅ 판정기 수정 (A 영역, PR에 @whans1996): `a051daef` LevelJudge·`878d16db` ForbiddenJudge 최상위 배열 응답 읽기
- ✅ Gemini 채점(김동환 선불 키, 사용자 승인): v1 재채점·v2 채점, 뺀 수 0, 429 0. 8개 공통 요약 `ev2-20261202/summary-common8.md`(jshell로 `EvalSummary.markdown`, LLM 호출 없음)
- ✅ `dcc0334d` docs: 08 4차 평가, 로드맵 EV-1r·EV-2 12/02·EV-3 추가·넘겨주기 12/02 B→A v2 점수·12/16 v3 점수, 04·05, E-2 spec 9절, 결정로그 2행. push 완료

## 바로 다음 할 일

1. PR 생성 (본문 `Roadmap: EV-1r`, `Roadmap: EV-2`, Closes #315, 공통 코드 변경 `LevelJudge`·`ForbiddenJudge` @whans1996) → CI·Codex 루프 → 머지. 머지 뒤 WBS "이 PR"을 PR 번호로
2. 동환님께 v2 점수 공유 (08 4차 평가 표)
3. 다음: SF-2 12/10 (K-3d 넘겨받기), EV-3 12/15 (새 GMS 키 필요). `../final-v1` worktree는 v1 ZIP 캐시가 있어 EV-3 뒤 `git worktree remove --force ../final-v1`

## 막힌 점 / 결정 필요

- 없음

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- Gemini 과금 키는 사용자 명시 승인 없이 쓰지 않는다 (`~/.vibenote/.env`에 지금 김동환 키)
