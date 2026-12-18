# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-18 22:29 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/issue-546-deploy-audit

## 현재 기능

**AU-1 배포 점검(12-18) 반영** (이슈 #546, 하나의 PR) · 브랜치 `feature/issue-546-deploy-audit` · spec `docs/specs/AU-1-deploy-audit-1218.md` (APPROVED) · 로드맵 AU-1 (12/18~12/20) · Opus/high
함께 진행 중: **O-1b 최종 배포** · 브랜치 `feature/O-1b-final-deploy` (PR② 기록 대기, 사람 작업)

## 진행

- [x] spec 승인 (9절 결정: 아카이브 200MB · 기본 브랜치 develop · 청중 해설 그대로 · 문의는 안내만)
- [x] C1 AC1~AC6 퀴즈 버그(규칙별 버림·생략 인용·긴 정답 허용·보충·재생성 횟수 반환 V71·mock 위반 fixture)
- [x] AC7 지도 연결 0개: Java 1차 색인을 JavaDeclarationScanner로(이 저장소 0 → 1,408개), scope=all 8s
- [x] AC8 400개 자르기 층·폴더 round-robin (최상위 패키지 5 → 31)
- [x] AC9·AC10 ConceptAnchor(애너테이션 토큰)로 개념 줄·퀴즈 conceptId 바로잡기
- [x] AC11 퀴즈 테스트 파일 제외·이름 맞히기 금지, AC12 긴 파일 앞머리(라이선스·import) 빼기
- [ ] AC13~AC18 → C2~C8(AC19~AC65) → 공통 AC66~68 → /pr-review → PR

## 바로 다음 할 일

1. push 결과 확인 (pre-push 전체 검증. 실패하면 `.harness/logs/verify-*.log`에서 FAILED 테스트)
2. AC13: `ExplainPrompts.overviewInput`에 기능 단서(API 경로 묶음 상위 5·최상위 패키지·진입점/starter/samples 단서) + overview 프롬프트 3수준 규칙, `OverviewPromptsTest`
3. AC14: 묻기 개요형 질문 근거 비면 개요·진입점 파일로 답 (`CodeQaServiceTest#AC14_*`)
4. AC15~AC18: FetchProperties 아카이브 200MB·코드 아닌 파일 제외, excluded-files API(V71 `excluded_files`), FE `estimateMinutes`, 크기 실패 안내

## 막힌 점 · 주의

- spec 4절 마이그레이션 이름을 실제 파일 `V71__au1_deploy_audit.sql`로 고칠 것, 3절 테스트 표 AC9·AC10 이름(ConceptAnchorTest·QuizConceptMatcherTest)
- V71·AnalysisConceptMapper.xml·LinkedConcept는 공통 → PR에서 @JoonseobKim 멘션. 실제 LLM·VM·`.env`·GitLab push는 사람
