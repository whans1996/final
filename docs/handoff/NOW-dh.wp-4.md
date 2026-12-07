# NOW — 김동환 동시 세션 레인 `wp-4`

> 레인 `wp-4`(worktree `.claude/worktrees/wp-4`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-07 11:29 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-4-analysis-request-pr2

## 현재 기능

**WP-4 PR②** (나중 AC18~AC26) · 브랜치 `feature/WP-4-analysis-request-pr2` · 레인 `wp-4` (BE :8081 · FE :5174) · spec `docs/specs/WP-4-analysis-request.md` 2절 PR②·3~5절

## 진행
- ✅ V46(조합·스택·지원 밖 열) · V47(`analyses.completed_at`, AC21용. updated_at은 수정에도 바뀌어 못 씀)
- ✅ AC25 `StackDetector` + 프롬프트 25개 `{{stack}}` · ✅ AC19 `UnsupportedFiles` → 상세 `unsupportedFiles`·`stackSummary`
- ✅ AC18 `truncated`·`aiReadChars` (목록은 SQL `LENGTH(CONVERT(content USING utf16)) DIV 2`, 선별만)
- ✅ AC21 `GET /api/analyses/estimate`, 상태 `estimatedSecondsLeft`, `updateStage`가 DONE일 때 `completed_at`
- ✅ AC20 상태·상세 `sameCommitAnalysisId` (같은 프로젝트·버전·수준의 이전 DONE, `<sql id="sameCommitAnalysisId">`)
- push: 첫 커밋 push가 실패했었다 — pre-push 도중 같은 build/에서 Gradle을 따로 돌려 컨텍스트 로딩 실패(코드 문제 아님). **pre-push 중에는 Gradle을 돌리지 않는다**

## 바로 다음 할 일
1. AC22·AC23 브랜치·폴더: `CreateAnalysisRequest.of(...)`에 `branch`·`subdir` 검증(`details.branch`·`details.subdir`, ZIP+branch 400) → `Analysis.newUrl` 조합 → `ProjectService.assignUrl`이 (주소, ref, subdir)로 찾기·이름 `repo (dev)`·`repo / backend` → `RepositoryArchiveFetcher.latestCommit/download`에 ref → 없는 브랜치 FAILED `ANALYSIS_022` → 팀 프로젝트 연결은 빈 조합만(`team` 매퍼 grep `source_url`) → latest-commit 배지 ref 기준. 테스트 `CreateAnalysisRequestTest#AC22_*`, `RepositoryArchiveFetcherTest`, `AnalysisScopeApiTest#AC23_*`
2. 그 뒤 FE AC18~AC26 (spec 5절), 산출물 ERD(03)·01 반영

## 막힌 점 / 결정 필요
- 없음

## 주의
- 공통 파일 V46·V47 → PR에서 @JoonseobKim 멘션. openapi.json·로드맵 충돌은 나중 PR이 `git merge origin/develop`
- 동시 세션: 메인 작업 트리(`feature/WP-10-team-status`)와 같은 파일을 고치지 않는다. 레인에서 `npm install` 금지
