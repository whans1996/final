# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-05 20:17 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/EV-3-v3-eval

## 현재 기능

**EV-3 v3 재평가** · 브랜치 `feature/EV-3-v3-eval` · spec `docs/specs/EV-3-v3-eval.md` **APPROVED** · AC1~AC3 끝남, AC4는 12/14 동결 뒤 · 로드맵 EV-3 12/15~12/16 · Opus/medium

## 진행
- ✅ AC2 Gemini 재채점 v1 8개·v2 9개 (12-03~12-04), 뺀 수 검사 통과
- ✅ AC3 가설 판정을 08 1.3절 "5차 프롬프트 평가 — EV-3 v3 (진행 중)"에 적음: H1 확인(D 오답 74건 모두 junior↔senior, 모두 파일 설명) · H2 확인(`D.full` − D +4.9~6.2%p) · H3 기각(금지 사실 senior 10/24). E 실패 없음 1·여럿 2·불일치 0
- 숫자 출처: `.harness/prompt-eval/ev2-e3-20261203/summary.md` + `*-grade.json` `details.forbiddenHits[].level`·`scores.E.answerIssues` (개수만 셈)

## 바로 다음 할 일
1. 12/14 동결 전까지 EV-3는 할 것 없음. AC4(동결 뒤): `backend/src/main/resources/prompts/_levels/junior.md`의 "왜"를 실행·호출 순서·데이터 전달 이유로 좁힘(H1), `prompts/file/senior.md` `explanation` 첫 문장에 설계 의도(H2), `prompts/quiz/*.md`·`quiz_check`에 "정답 여럿" 겨냥 문장(E). senior 기준표는 고치지 않음(H3 기각). PR에 @whans1996
2. 12/15 새 GMS 키 확인(AC1) → dev 시험 → v3 실행·채점(`-Pbaseline`=`ev2-e3-20261203`)

## 막힌 점 / 결정 필요
- 없음

## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출은 사용자 승인 뒤에만. Gradle 한 번에 하나. stash pop 금지
