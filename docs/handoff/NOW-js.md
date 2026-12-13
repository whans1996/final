# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-14 05:52 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/EV-3-v3-eval

## 현재 기능

**EV-3 v3 재평가** · 브랜치 `feature/EV-3-v3-eval` · spec `docs/specs/EV-3-v3-eval.md` **APPROVED** · AC1~AC6 끝남, **AC7 Gemini 채점 끝(12-14 05:51)·AC8 채택 결정 대기** · 로드맵 EV-3 12/15~12/16 · Opus/medium

## 진행
- ✅ AC2 재채점 · AC3 판정(H1 확인 · H2 확인 · H3 기각 · E 여럿 2/3)
- ✅ AC4 (5a2f3b78): H1 `_levels/junior.md`+`file/junior.md`, H2 `file/senior.md`, E `quiz/*.md`·`quiz_check/common.md`, `PromptTemplatesTest` EV3_AC4 3개
- ✅ AC5: dev `DS-02-01` GMS 39회·실패 0 → 스키마 100%·근거 100%. 채점기 O/X 수정(76af1b55) 뒤 E 기계 0.92
- ✅ AC1 Gemini 동의·GMS 잔여 사람 확인 · ✅ AC6 9개 모두(예상 14,616)
- ✅ AC7 GMS: 9개 342회. GMS 일시 오류(RestClientException) 7회 난 5개 재실행(02-07·03-03은 2번) → 오류 0. 옛 보고서는 `ev3-20261213-gmserr/`. `-Pjudge=none` 하한: 스키마 3그룹 100% ✅, 근거 low 90.0% ❌
- ⚠️ 교란: EV-2(12/02) 뒤 분석 코드 변경. DS-02-09는 v2 API 탐지 0개 → v3 45개(라벨 밖 44) → 흐름 근거 20→50건·유효 62%, low API 정밀도 100→75.6%. 프롬프트 탓 아님(#436 Express 접두 등 추정). C 정밀도 7~16%p 하락도 카탈로그 상한(13장 잘림) 영향 가능

- ✅ AC7 Gemini: 2h17m, 뺀 수 0 (DS-03-03 B 금지만 1/3 ⚠️, 판정 응답 형식 불일치). 결과 `ev3-20261213/summary.md`
- AC8 요지: ③ 겨냥 지표 개선(high D +4.6%p, high B 5→1) ✅ · ② 새 ❌ 많음: E 정답 유일 none −7.8·high −6.1%p, E 오답 보기 −0.3~0.7, C 정밀도·API·근거(코드 변화 교란), E는 WP-7b O/X 추가도 교란
## 바로 다음 할 일
1. 사람이 AC8 결정(spec대로 v2 유지 / 부분 채택 등)과 DS-03-03 B 처리 결정
3. AC8 채택(v2 유지면 revert) → AC9 08 소절·결정로그·로드맵·WBS·간트 → reviewer → PR(`Roadmap: EV-3`, @whans1996, "공통 코드 변경": 프롬프트 7개·`PromptTemplatesTest`·`QuizCheck`·`QuizCheckTest`)
4. #451 O-1a 가입·ST-1 B 화면 확인 → ST-1 PR `Closes #451` · ST-1 B 산출물(03 ERD V56~V66, 06, 09)

## 막힌 점 / 결정 필요
- 없음. 레인 `final-v1`은 사용자가 `! git worktree remove ../final-v1`로 지우기로 함

## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출은 사용자 승인 뒤에만(prompt-evaluator). Gradle 한 번에 하나(`.harness/gradle.lock`은 만들지 말 것). stash pop 금지
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다
