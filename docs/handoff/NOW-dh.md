# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-14 17:33 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/UC-3-analysis-input

## 현재 기능

UC-3 분석 입력·스택 (#486) · `feature/UC-3-analysis-input`(UC-2 브랜치에서 갈라짐) · spec APPROVED (`docs/specs/UC-3-analysis-input.md`, 12-14 사용자 "uc-2, uc-3를 머지전까지 진행해") · Opus/high

## 진행

- [x] UC-2 PR #508 열림 (Codex 루프 background 진행 중, CI 진행 중). 머지는 사람
- [x] UC-3 spec 작성·승인 (1.1절 기본값 10개, AC1~AC14)
- [ ] UC-3 구현: Q1·Q2 도우미 → Q3 → Q13 → Q14 → Q4 → Q5·Q7 → Q6 → Q8 → 문서 → PR
- [ ] UC-8(#491): develop에서 spec → 구현 → PR

## 바로 다음 할 일

`ExplainPrompts`에 `layerRoundRobin(files)`·`numberCodeLines(content)`(numberLines 뒤 package·import 한 줄 거르기) 추가 → `ConceptPromptsTest`·`QuizPromptsTest`에 UC3_AC1·AC3·AC4 실패 테스트 → `ConceptPrompts.input`·`QuizPrompts.input` 순서 바꾸기. PR #508 Codex 결과가 오면 먼저 처리(UC-2 브랜치로 switch).

## 막힌 점

없음.

## 주의

- V68, QUIZ_002·003·004. UC-3: 면접 `visibleLines`는 마지막 줄 번호로, 읽지 않은 확장자는 `AnalysisMapper.findUnsupportedExtensions`(문자열 JSON), stack_summary 200자. 실호출은 사람 요청 때만
