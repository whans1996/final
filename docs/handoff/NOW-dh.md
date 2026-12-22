# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-22 17:55 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-4-card-expansion

## 현재 기능

**K-4·TR-1·AS-1 발표 전 밤샘 묶음 (PR 1 마무리 중)** · 브랜치 `feature/K-4-card-expansion` · @dh-home · spec 3개 APPROVED, 원칙 기획서 7.14

## 진행

- [x] TR-1 AC1~AC5 구현 (모두 미커밋): AC1 문구, AC2 welcome→/try, AC3 `LearningMapper.xml` AGAIN, AC4 `PostingKeywords.uncovered()`+FE testid posting-uncovered, AC5 `JourneyService` Solve.failed·retryLeft·Next QUIZ_FAILED + FE `utils/journeyNext.js`
- [x] 06 화면설계서 AC1·AC4·AC5 반영, UI 보존 목록 `docs/점검/2026-12-22-UI-보존목록/`(README+3) 작성, #618에 요약 댓글
- [x] K-4 카드 10묶음 작성 완료, 대조 통과 9묶음(.harness/k4/verify-*.md). jpa-db 대조 진행 중
- [ ] 확인 대기: BE `JourneyApiTest`·`OpenApiExportTest`·Posting·CareerReadiness·ConceptLearningStatus 실행 중, FE vitest 실행 중

## 바로 다음 할 일

1. 테스트 결과 확인 → `node scripts/export-api-doc.mjs`(07) → TR-1 커밋 `feat(TR-1): …`(BE·FE·openapi·01·06·07)
2. 보존 목록 커밋 `docs(TR-1): UI 보존 목록` 
3. jpa-db 대조 끝나면 `node scripts/seed-build.mjs` 1번(기동 시간 전후 측정) → `node scripts/verify.mjs seed` → 카드 커밋, K-4 spec 부록에 대조 결과(verify-*.md 합계) 기록
4. push(pre-push가 미커밋 변경 있으면 거부 — 모두 커밋 후) → #618에 보존 목록 링크 댓글 → `/pr-review`, PR 본문 `Roadmap: K-4`·@JoonseobKim·화면 변경·testid

## 막힌 점 · 주의

- push 거부 원인: 검증 영역 미커밋 변경. 원격은 a2122944(578710d7 미반영)
- `scratchpad/doc1` 임시 worktree(feature/DOC-1-submission)는 가드가 편집·강제 삭제를 막음 → 사용자에게 삭제 확인 질문 중. 그 안 사본은 무시
- 머지·재배포·GitLab push는 사람. 01:00 뒤 새 항목 없음. verify는 한 번에 하나
