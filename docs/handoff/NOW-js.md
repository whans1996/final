# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-13 03:48 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/EV-3-v3-eval

## 현재 기능

**EV-3 v3 재평가** · 브랜치 `feature/EV-3-v3-eval` · spec `docs/specs/EV-3-v3-eval.md` **APPROVED** · AC2·AC3·AC4·**AC5 끝남(12-13)**, AC1 Gemini 동의 남음 · 로드맵 EV-3 12/15~12/16 · Opus/medium

## 진행
- ✅ AC2 재채점 · AC3 판정(H1 확인 · H2 확인 · H3 기각 · E 여럿 2/3)
- ✅ AC4 (5a2f3b78): H1 `_levels/junior.md`+`file/junior.md`(사용자 선택), H2 `file/senior.md`, E `quiz/*.md`·`quiz_check/common.md`, `PromptTemplatesTest` EV3_AC4 3개
- ✅ AC5 (12-13 승인): dev `DS-02-01` 1회 GMS 39회·실패 0 → 스키마 최종 100%·근거 유효율 100%(95/95). 보고서 `.harness/prompt-eval/20261213-032511-DS-02-01-all.json`
- ✅ 채점기 버그: E 기계 검사가 WP-7b O/X(보기 2개)를 모두 실패 처리 → `QuizCheck.mechanical` 수정(사용자 선택, spec 8절 예외·결정로그) → 판정 없이 재채점 0.68 → 0.92 (`.harness/prompt-eval/ac5-ox-regrade/`). 남은 2 = 위치 언급 1·"두 번째 요소" 오탐 1(v2·v3 공통, 안 고침)
- 🟡 AC1: GMS 잔여는 12-13 실행 **전** 30000. AC5 뒤 key-info는 권한 분류기가 거부해 못 봄(토큰 입력 167,513·출력 49,962) → 사람이 확인
- 참고 AC6: 예상 12,180 × 1.2 ≈ 14,616 < 잔여 × 0.8 → 잔여가 18,270 이상이면 9개 모두

## 바로 다음 할 일
1. 사람이 GMS key-info 잔여 확인 + 김동환 Gemini 사용 동의(AC1) + 새 GMS 키를 김동환에게 저장소 밖으로 전달
2. AC6: 잔여 R로 저장소 고르기(9개 기대) → 사람 승인 → AC7: prompt-evaluator로 eval 9개 v3 실행(`-Pstage=all -Plevel=all`, EV-2 설정) → `ev3-<날짜>/`에 모아 `-Pjudge=none` 예상 호출 → 승인 → `-Pbaseline=.harness/prompt-eval/ev2-e3-20261203 -Pjudge=gemini -Pseed=42`. **주의**: v2 기준선 보고서에는 O/X가 없어 E 비교에 문항 유형 차이를 적는다
3. AC8 채택(v2 유지면 revert) → AC9 08 소절·결정로그·로드맵·WBS·간트 → reviewer → PR(`Roadmap: EV-3`, @whans1996, "공통 코드 변경": 프롬프트 7개·`PromptTemplatesTest`·`QuizCheck`·`QuizCheckTest`)
4. #451 O-1a 가입·ST-1 B 화면 확인 → ST-1 PR `Closes #451` · ST-1 B 산출물(03 ERD V56~V66, 06, 09)

## 막힌 점 / 결정 필요
- 없음. 레인 `final-v1`은 사용자가 `! git worktree remove ../final-v1`로 지우기로 함

## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출은 사용자 승인 뒤에만(prompt-evaluator). Gradle 한 번에 하나(`.harness/gradle.lock`은 만들지 말 것). stash pop 금지
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다
