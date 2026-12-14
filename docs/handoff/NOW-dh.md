# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-14 15:59 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/UC-2-quiz-trust

## 현재 기능

UC-2 퀴즈 신뢰 (#485) · `feature/UC-2-quiz-trust` · spec APPROVED (`docs/specs/UC-2-quiz-trust.md`, 12-14 사용자 "uc-2, uc-3를 머지전까지 진행해" + UC-8 추가) · Opus/high

## 진행

- [x] spec 작성·승인 (1.1절 기본값 8개)
- [ ] BE Q9·Q11·Q12 파서·입력·프롬프트·스키마·mock → Q10 검수 → 평가 지표 → R1·R2 신고·정답률 → FE → 문서
- [ ] 이어서 UC-3(#486, UC-2 브랜치 위에서) → UC-8(#491, develop에서) 각각 PR까지

## 바로 다음 할 일

`QuizResponseParserTest`에 근거(evidence) AC1·AC2·길이 AC5 실패 테스트 → `QuizResponseParser.question`에 근거·길이 검사 (입력 원문은 `QuizPrompts.Input`에 fileNo→내용 맵으로 전달).

## 막힌 점

없음.

## 주의

- 마이그레이션 V68 (`node scripts/next-migration.mjs` 확인 12-14)
- 새 에러 코드 QUIZ_002·003·004
- 실호출은 OpenAI 키(`~/.vibenote/.env` `OPENAI_API_KEY`, dh-home ✅). O-1c AC10 dev 실호출은 사람 요청 때
