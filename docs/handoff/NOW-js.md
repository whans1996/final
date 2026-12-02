# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-02 09:09 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/EV-1r-v1-regrade

## 현재 기능

**EV-1r v1 재채점 (E-2 채점기 기준선)** · 브랜치 `feature/EV-1r-v1-regrade` · 로드맵 EV-1r 12/08~12/09 (사전 작업 12/02~12/07) · spec `docs/specs/E-2-rubric-pairwise.md` 9절 · 추천 Opus/medium

## 진행

- ✅ PR #308·#309·#310 머지(12/01), #205·#259·#288 닫힘. 상대 E-2 PR #313 머지(12/02) → A→B E-2 넘겨받기 끝
- ✅ 12/02 js-home: B 산출물 03·06·09·`Schema.sql`을 #304 이후 develop과 대조 → V21·DS-06까지 상대 PR이 이미 반영, 고칠 것 없음
- js-home에는 `.harness/prompt-eval/`(EV-1 원 보고서, gitignore)이 없다 → 사전 작업은 js-ssafy에서만

## 바로 다음 할 일

1. **js-ssafy**: `.harness/prompt-eval/ev1-20261127-v2/`의 DS-03-02 보고서 생성 시각 확인 → 08:59 시범(`9031e8f0`) 것인지 확정. 원 보고서·fixture ZIP 개수도 세어 E-2 spec 9절 "아직 빈칸"에 적는다
2. 시범 것이면 DS-03-02만 develop `5b96f367`에서 다시 실행 (GMS 약 33회, **사람 승인 후 `prompt-evaluator`**). 아니면 하지 않는다
3. 12/08~12/09 EV-1r: 9개 보고서를 E-2 채점기(`promptGrade`, Gemini `gemini-3.5-flash-lite`만)로 다시 채점 → 기준선 폴더 확정 (EV-2 `-Pbaseline`에 씀). 호출 수는 AC9 미리 보기로 먼저 확인
4. #267 상대(dh-home) 확인 답 오면 닫기. 12/10 K-3d 넘겨받기 → SF-2

## 막힌 점 / 결정 필요

- 사전 작업은 js-ssafy PC 필요 (js-home 불가)

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 07 REST API 명세는 `anyOf`를 "(복합 스키마)"로 표기한다
