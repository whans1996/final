# NOW — 김동환 동시 세션 레인 `wp4`

> 레인 `wp4`(worktree `.claude/worktrees/wp4`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-06 11:34 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-4-analysis-request

## 현재 기능

**WP-4 분석 요청·진행** (#357) · 브랜치 `feature/WP-4-analysis-request` · 레인 `wp4` (BE :8081 · FE :5174) · spec `docs/specs/WP-4-analysis-request.md` **APPROVED (12-06)** · PR① 구현 시작 전

## 진행
- ✅ develop 합침 (171커밋, 충돌 3곳: 로드맵·WBS는 develop 기준 + WP-4 행만 spec 초안 것, NOW-dh.md는 develop 것)
- ✅ spec 반영: 에러 코드 `ANALYSIS_020`(취소 409)·`021`(취소 사유)·`022`(PR② 브랜치), 마이그레이션 PR① **V41**(V40은 B WP-13a), 탭 제목 `usePageTitle`(#399), 지원 코드 안내 `supportedStacks.js`(#399, AC13으로), 부품 `RowList`·`StepRail`·`ConfirmDialog`(#392), UV-1 토큰(#389), WP-2 감시·LLM 비용 가드(AC3·AC6), 랜딩 링크는 `LandingSample.vue`
- PR①에 `Closes #389 #392 #399`, `Refs #357`

## 바로 다음 할 일
1. `/implement WP-4` PR①: `node scripts/next-migration.mjs` → `V41__analysis_queue_recent_files_recommend_calls.sql` → BE red: `recommendation/RecommendationDeadlineTest`(AC1·AC2) → `RecommendationLimitApiTest`(AC3·AC4, `AiLimitKind.RECOMMENDATION`) → `analysis/AnalysisQueueApiTest`(AC6) → `AnalysisStatusRecentFilesTest`(AC7) → `AnalysisCancelApiTest`(AC9) → `analysis/sample/SampleApiTest`(AC14·AC15)
2. FE: `usePolling` hiddenInterval(AC12) → 진행 화면(AC8·AC10·AC11) → 요청 화면(AC13) → `/samples`·샘플 띠(AC16·AC17) → 추천 aiPending(AC5)

## 막힌 점 / 결정 필요
- 사람: SSAFY GMS 이용 조건·강사 명세서 ID 이력(12/08), GCP·DuckDNS·봇 토큰(12/10) — 점검 문서 1.8절

## 주의
- 레인: `npm install` 금지(node_modules는 메인 junction), 메인 작업 트리 `git switch` 금지. NOW-dh.md는 메인 세션 것
- 공통 파일(`SecurityConfig`·`application.yml`·`usePolling.js`·`router`) + B 파일 `LandingSample.vue` → PR에서 @JoonseobKim 멘션
- WP-4 계획 12/06~12/07, WP-7이 12/07~12/08로 바로 뒤
