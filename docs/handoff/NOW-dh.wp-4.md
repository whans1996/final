# NOW — 김동환 동시 세션 레인 `wp-4`

> 레인 `wp-4`(worktree `.claude/worktrees/wp-4`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-07 10:52 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-4-analysis-request-pr2

## 현재 기능

**WP-4 PR②** (나중 AC18~AC26) · 브랜치 `feature/WP-4-analysis-request-pr2` · 레인 `wp-4` (BE :8081 · FE :5174) · spec `docs/specs/WP-4-analysis-request.md` 2절 PR②·3~5절

## 진행
- ✅ V46 `V46__analysis_source_scope_stack_unsupported.sql` (analyses 5열·projects 2열 + 유니크 키 `uk_projects_user_scope`, 브랜치·폴더 열은 ascii로 키 길이 3072바이트 안)
- ✅ AC25 `analysis/stack/StackDetector` + 프롬프트 25개 첫 줄 `{{stack}}`(추천 제외, spec 23→25 고침) + `ExplainPrompts.stack` + 호출부 8곳·`FlowSource.stackSummary`·`EvalPipeline`
- ✅ AC19 `ZipArchiveReader` 지원 밖 파일 셈(`UnsupportedFiles`, `IndexResult.unsupported`) → `AnalysisService.saveIndexSummary` → 상세 `unsupportedFiles`·`stackSummary`·`sourceRef`·`sourceSubdir`
- ✅ `ZipArchiveReader.read(zip, subdir)`는 미리 넣음 (AC22에서 테스트)
- 테스트: `StackDetectorTest`·`ZipArchiveReaderTest#AC19_*`·`PromptTemplatesTest#AC25_*`·`AnalysisUnsupportedFilesApiTest` green

## 바로 다음 할 일
1. AC18 `GET /files`·`/files/{id}`에 `truncated`·`aiReadChars` (`AnalysisFileSummaryResponse`·`AnalysisFileResponse`, 원문 길이 > `explain.max-file-chars` 이고 selected일 때). 테스트 `analysis/AnalysisFileTruncatedTest#AC18_*`
2. AC21 `GET /api/analyses/estimate` + 상태 `estimatedSecondsLeft` (`AnalysisEstimateApiTest`)
3. AC20 `sameCommitAnalysisId` (상세·상태), AC22·AC23 브랜치·폴더(`CreateAnalysisRequest` branch·subdir, `RepositoryArchiveFetcher` ref, `ProjectService.assignUrl` 조합, 팀 연결은 빈 조합만), 그 뒤 FE(AC18~AC26)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 공통 파일 V46 → PR에서 @JoonseobKim 멘션. 메인 세션(WP-10)과 openapi.json·로드맵 충돌은 나중 PR이 `git merge origin/develop`
- 동시 세션: 메인 작업 트리(`feature/WP-10-team-status`)와 같은 파일을 고치지 않는다. 레인에서 `npm install` 금지
