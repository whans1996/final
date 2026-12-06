# NOW — 김동환 동시 세션 레인 `wp4`

> 레인 `wp4`(worktree `.claude/worktrees/wp4`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-06 12:02 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-4-analysis-request

## 현재 기능

**WP-4 분석 요청·진행** (#357) · 브랜치 `feature/WP-4-analysis-request` · 레인 `wp4` (BE :8081 · FE :5174) · spec `docs/specs/WP-4-analysis-request.md` **APPROVED** · PR① 구현 중 (BE 끝, FE 시작)

## 진행
- ✅ BE AC1~AC4 추천 마감·백그라운드·한도·실패 유예 (`RecommendationReasonJobs`, V41 `recommendation_llm_calls`)
- ✅ BE AC6 QUEUED·`queuePosition`, AC7 `recentFiles`(explained_at), AC9 `POST /cancel`(ANALYSIS_020·021, 취소 뒤 저장 안 함, 40 미만 한도 제외)
- ✅ BE AC14·AC15 `GET /api/samples`·`/api/samples/{id}/quiz` (`analysis/sample/`, `SAMPLE_ANALYSIS_IDS`)
- 공통 파일 바꿈: SecurityConfig(샘플 2줄), V41, compose.yml·.env.example, ErrorCode, conventions.md → PR에서 @JoonseobKim

## 바로 다음 할 일
1. FE: `src/api/analyses.js` `cancelAnalysis`·업로드 진행률, `src/api/samples.js`(새), `recommendations.js` 시간 제한 35초
2. `composables/usePolling.js` 숨김 탭 멈춤·`hiddenInterval`(AC12) → 진행 화면(AC8·AC10·AC11 `usePageTitle`·`useCompletionNotice`) → 요청 화면(AC13 빠진 것 목록·`supportedStacks`) → `/samples`·`SampleTourBand`·`SampleQuiz`(AC16·AC17) → 추천 aiPending 20초 1회 재조회(AC5)
3. contract-checker·ui-verifier, 산출물(ERD·요구사항·화면설계), `/pr-review`

## 막힌 점 / 결정 필요
- 없음

## 주의
- 레인: `npm install` 금지(node_modules는 메인 junction), 메인 작업 트리 `git switch` 금지
- B 파일 `LandingSample.vue` 링크 1개 → @JoonseobKim. PR①에 `Closes #389 #392 #399`, `Refs #357`
