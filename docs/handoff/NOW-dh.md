# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-14 17:54 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/UC-2-quiz-trust

## 현재 기능

UC-2 퀴즈 신뢰 (#485) PR #508 완료 표시 · 다음 UC-3 (#486) `feature/UC-3-analysis-input` · UC-8 (#491) · 12-14 사용자 "uc-2, uc-3를 머지전까지 진행해" + "uc-8도 진행해" (머지는 사람) · Opus/high

## 진행

- [x] UC-2 PR #508: CI 초록, Codex ✅ 599b9bc (재리뷰 2회), 완료 표시 커밋(spec DONE·로드맵 UC-2 12/14, UC-3 12/14~12/15·UC-8 12/15~12/16로 당김·WBS·간트). **머지는 사람이 GitHub에서**
- [x] UC-3 커밋: 57803866 spec, 3457ab8c 개념 입력(Q1·Q2·Q3·Q13), a0a51aeb 퀴즈 입력·근거 파일당 2문항(⌈max/파일 수⌉까지), 92753948 면접 라운드로빈·import 빼기(Q14)
- [ ] UC-3 남은 것: Q4 StackDetector 확장, Q5 개요 빌드·설정 요약(`{{buildSummary}}`, `AnalysisMapper.findUnsupportedExtensions`), Q6 techStack 정리, Q7 프롬프트 예시 교체, Q8 ImportanceRanker 빌드·설정 고정 자리
- [ ] UC-3 PR(`Roadmap: UC-3`, `Closes #486`) → Codex → UC-8 develop에서 spec

## 바로 다음 할 일

`git switch feature/UC-3-analysis-input` → `git merge feature/UC-2-quiz-trust`(완료 표시 받기) → Q4: `backend/src/main/java/com/vibenote/analysis/.../StackDetector.java`에 DB·Flyway·Liquibase·GraphQL·Spring Security·JWT 감지, 요약 "{back} 백엔드와 {front} 프런트, DB {db}" 200자, `StackDetectorTest`에 `UC3_AC6`·`UC3_AC7`.

## 막힌 점

없음.

## 주의

- UC-3 면접 순서가 바뀌어 `InterviewNotMineTest` 파일 번호를 새 순서로 맞춤. 퀴즈 파일당 상한은 `QuizResponseParser.perFileCap(sources, max)`. 실호출은 사람 요청 때만
