# NOW — 김동환 동시 세션 레인 `wp-4`

> 레인 `wp-4`(worktree `.claude/worktrees/wp-4`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-07 12:23 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-4-analysis-request-pr2

## 현재 기능

**WP-4 PR②** (나중 AC18~AC26) · 브랜치 `feature/WP-4-analysis-request-pr2` · 레인 `wp-4` (BE :8081 · FE :5174) · spec `docs/specs/WP-4-analysis-request.md` 2절 PR②·3~5절

## 진행
- ✅ BE AC18~AC26 전부 (V46·V47, `StackDetector`·`UnsupportedFiles`·`truncated`·estimate·`sameCommitAnalysisId`, AC22·AC23 `SourceScope`·조합별 프로젝트·브랜치 수집·`ANALYSIS_022`·팀 연결 빈 조합만)
- ✅ FE AC18~AC21·AC24·AC26 (파일 탭 배지, 개요 스택·지원 밖, 진행 남은 시간·같은 커밋, 요청 화면 예상·고급 칸 `utils/sourceScope.js`·ZIP 팀 안내·사전 안내, 팀 프로젝트 안내) — 커밋 8c66fee5
- ✅ contract-checker 반영(미커밋): 상태 `errorCode` 허용 값 `ANALYSIS_022`, 400 설명 branch·subdir, latest-commit 설명, spec 3절·AC22 202, conventions 에러 표
- ✅ 산출물 01·03·06 반영(미커밋)
- push: d08d30a1 push 중 (pre-push 전체 검증). 첫 push는 `QuizPromptsTest` {{stack}} 누락으로 거부 → 고침

## 바로 다음 할 일
1. push 결과 확인 → `cd backend && ./gradlew spotlessApply` → `OpenApiExportTest`로 openapi.json 재생성 → 미커밋(DTO·컨트롤러 설명·docs) 커밋 `docs(WP-4): 계약 점검 반영·산출물` → push
2. ui-verifier: BE :8081(`bootRun --args='--spring.profiles.active=local --server.port=8081'`)·FE :5174로 요청 화면 고급 칸·개요 스택·파일 배지·진행 화면 확인
3. `/pr-review` (PR 본문 `Closes #357`, `Roadmap: WP-4`, @JoonseobKim 멘션: V46·V47·ErrorCode·conventions·TeamProjectMapper·TeamProjectView)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 공통 파일 V46·V47·ErrorCode·conventions → PR에서 @JoonseobKim 멘션. openapi.json·로드맵 충돌은 나중 PR이 `git merge origin/develop`
- 메인 WP-10이 `TeamProjectMapper.xml`·`TeamProjectView.vue`를 고친다(다른 줄). 새 팀 매퍼 쿼리가 `projects`를 주소로 잇는다면 빈 조합(`source_ref=''`·`source_subdir=''`) 조건을 맞춘다
- 팀 테스트(`@Transactional`)는 같은 요청 두 번이면 MyBatis 세션 캐시가 앞 결과를 준다 → 시나리오를 나눈다
- pre-push 중에는 Gradle을 돌리지 않는다. 레인에서 `npm install` 금지
