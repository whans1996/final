# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-05 20:15 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/EV-3-v3-eval

## 현재 기능

**EV-3 v3 재평가** · 브랜치 `feature/EV-3-v3-eval` · spec `docs/specs/EV-3-v3-eval.md` **APPROVED** · 진행 AC3 · 로드맵 EV-3 12/15~12/16 · Opus/medium

## 진행
- ✅ AC2 Gemini 재채점 (12-03 21:21 ~ 12-04 22:11, 잠자기로 중간 멈춤 뒤 이어서 끝남): v1 `.harness/prompt-eval/ev1r-e3-20261203` 8개, v2 `ev2-e3-20261203` 9개(`-Pbaseline`=v1), 두 폴더 `summary.md` 있음. 뺀 수 검사 통과 (최대 약 3%, 판정 건너뜀 없음)
- ✅ #243은 김동환 AM-1 PR #355에서 처리·닫힘
- develop 자동 병합으로 V31~V37·openapi·build.gradle이 들어옴 (이 브랜치는 문서만 바꿈)

## 바로 다음 할 일
1. AC3: `.harness/prompt-eval/ev2-e3-20261203/summary.md`로 H1(D 오답 중 junior↔senior 칸 절반 이상)·H2(`D.full` − 기존 D ≥ +3%p)·H3(v2 금지 사실 중 senior 절반 이상 + 단계별 절 파일·흐름 출력 다수) 판정과 E 정답 유일 실패 유형별 수를 `docs/산출물/08-외부API-생성형AI-활용.md`에 개수·비율로 적는다
2. 프롬프트 수정(AC4~)은 12/14 동결 뒤. 새 GMS 키는 12/15 확인

## 막힌 점 / 결정 필요
- 없음

## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출은 사용자 승인 뒤에만. Gradle 한 번에 하나. stash pop 금지
