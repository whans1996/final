# NOW — 김동환 동시 세션 레인 `ax-1`

> 레인 `ax-1`(worktree `.claude/worktrees/ax-1`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-17 21:28 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/AX-1-ai-full-file-analysis

## 현재 기능

**AX-1** AI 전체 파일 분석 확장 · 브랜치 `feature/AX-1-ai-full-file-analysis` · 레인 `ax-1` (BE :8082 · FE :5175, DB `vibenote_ax_1`) · spec `docs/specs/AX-1-ai-full-file-analysis.md` APPROVED · `/implement` C1·C2·C3 push 완료 → 다음 C4 (새 세션에서)

## 진행
- C1 BE `0c46a692`, C2 FE `664e6e62` (층 지도·요청 화면 스위치)
- C3 요청 경로 커밋 `b9a07759` (AC22~AC25), develop 병합 `4c61cd40`(NU-2 #533 포함 → C6 시작 가능): `analysis/full/StaticRouteBuilder`(FE 호출 → 컨트롤러 → 서비스(인터페이스면 Impl) → 매퍼 → XML, `ApiDetector.handlers`로 핸들러 이름), `RouteNarrator`(gpt-4.1 `route` 단계 5개씩, 이름 실존 검사 → 한 번 다시 → 단계 `grounded=false`, 캐시 키에 프롬프트 버전·모델), `FullAnalysisJob` ROUTE 단계(API 0개면 SKIPPED·total 0), `GET /routes`(비주인은 단계 파일 모두 선별인 경로만, SecurityConfig 공개 GET 추가), FE `RouteList.vue`를 `AnalysisFlowsTab` 맨 위 "모든 요청 경로" 접힘에(열 때 불러옴, "자세한 흐름 만들기" = 정상 경로 흐름 요청)
- 테스트: `StaticRouteBuilderTest`·`RouteIntegrationTest`(BE), `RouteList.spec`·`AnalysisFlowsTab.spec` AX-1 묶음(FE)

## 바로 다음 할 일
1. 새 세션: `/pickup` → `git merge origin/develop` → C4 (AC26~AC33). DIGEST의 `verifies`·`targets`·`schemaChange`는 C1 `DigestGenerator`에 이미 있다 (AC26·AC27 BE). 남은 것:
   - AC26·AC27 지도: `FileDigestResponse.testedBy`(같은 분석에서 `extra.targets`에 이 경로가 있는 test 파일) 채우기, `MapNodePanel.vue`에 "이 파일을 확인하는 테스트 N개"·데이터 층 migration 버전 순 목록
   - AC28·AC29 EXPAND: 새 `LlmStage.CONCEPT_EXPAND`(`prompts/concept_expand/common.md`, 상위 모델) + 근거 `파일:줄` 실존 검사 → `analysis/concept/ConceptExtractor` 규칙으로 기존 개념 매칭, `analysis_concepts.origin=EXPANDED`; 이어 `quiz/QuizGenerator` 기존 quiz·quiz_check로 개념당 2문항 `quiz_questions.origin=EXPANDED`, 퀴즈 탭 "전체 파일에서 더 찾은 문항" 묶음
   - AC30·AC31 EMBED: `analysis/qa/ChunkEmbeddingMapper`(code_chunk_embeddings 재사용)·mock 해시 가짜 임베딩, `ChunkRetriever`에 전체 조각 벡터 후보 + 파일 요약 문장 후보
   - AC32·AC33 변경 지도: `/map?changed=true`·`change`·`base`·`deletedFiles`, 패널 "이전 요약 → 지금 요약"(기준 분석 content_hash로 file_digests), LayerMap "바뀐 파일만" 필터
2. C5 (AC34~AC39), C6 (NU-2가 12-17 머지돼 이 브랜치에 들어옴). PR은 C5 뒤 또는 12/19 목표로 사용자와 정해 연다

## 막힌 점 / 결정 필요
- 없음

## 주의
- `AnalysisDetailView.vue`는 C6에서만 고친다 (NU-2 결과를 받은 뒤라 겹침 없음)
- 공통 파일(SecurityConfig·ErrorCode·IntegrationTestBase·V69) 변경 → PR에 @JoonseobKim 멘션. 테스트 기본 `analysis.full.enabled=false`
- `FullRunProperties`에 필드를 더하면 테스트 2곳(`FullRunIntegrationTest`·`LlmCallGateTest`)의 생성자도 고친다
