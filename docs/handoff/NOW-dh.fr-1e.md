# NOW — 김동환 동시 세션 레인 `fr-1e`

> 레인 `fr-1e`(worktree `.claude/worktrees/fr-1e`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-22 06:53 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/FR-1e-interview-match

## 현재 기능

**FR-1f** 자소서·공고·뉴스 · 브랜치 `feature/FR-1f-cover-job-news` (FR-1e 위에 쌓임, FR-1e 3341835e까지 병합) · 레인 `fr-1e`(BE :8085 · FE :5178) · spec `docs/specs/FR-1-flow-redesign.md` 2.6절 AC67~AC77, 0.3 `COVER_LETTER_QUESTION`·`NEWS_TAG`, 0.5 API, 0.6 파일 소유 · 마이그레이션 **V83** (next-migration 확인됨)

## 진행
- **FR-1e PR #595**: develop(FR-1a #584·FR-1d #592) 병합 37fde683·f7169859 (custom_unit = develop 것, interview_claims·match = FR-1e 것, CODEOWNERS·ERD·WBS·간트 양쪽 행) + 다시 배우기 `roomLink(id,'LEARN',{unitId})` 8514681a. **원격은 아직 8bd9c915 → GitHub에서 충돌(CONFLICTING)**. 로컬 push는 dh-home에서 메모리 부족으로 두 번 실패(첫 번째는 FE 시간 초과 2개, 따로 돌리면 통과)
- FR-1f ✅ AC72·AC73 (9d46a6dd): DS-12 HN·DS-13 기술블로그 RSS 5곳, 09-데이터셋·WP-8 재확인
- FR-1f ⬜ AC74~AC76 뉴스, AC67~AC69 자소서 질문, AC70·AC71 job-focus. AC77 [나중]. **코드는 아직 없다** (설계만, 아래)

## 바로 다음 할 일
1. **FR-1e**: `git switch feature/FR-1e-interview-match` → tip이 wip라 `git commit --allow-empty -m "chore(FR-1e): …"`처럼 정식 커밋을 하나 얹고 `git push` (pre-push 전체 검증 약 20분, 다른 레인과 겹치지 않게) → `node scripts/codex-review.mjs 595 --request --wait --status` (백그라운드) → CI 초록 확인 → 사람 머지 (Squash)
2. **FR-1f** V83 `V83__fr1f_news_cover_letter_questions.sql`: `news_items(id, source VARCHAR(30), url VARCHAR(500) UNIQUE, title VARCHAR(300), excerpt VARCHAR(200) NULL, published_at DATETIME NULL, concept_keys JSON, created_at)` + `interview_questions.cover_letter_id BIGINT NULL`
3. BE `news/*`: `NewsProperties`(`app.news.collect-cron` 기본 `0 0 */3 * * *`, 타임아웃 5s, HN 30개·피드당 10개, 피드 목록 = datasets.json DS-13) · `NewsFeedReader`(RSS `item`·Atom `entry`, Work24Client.parse처럼 DTD 끔·FEATURE_SECURE_PROCESSING, 태그 제거 200자) · `HackerNewsClient`(RestClient, Work24Client 생성자 패턴 `withTimeout=false`로 MockRestServiceServer) · `NewsCollector`(@Scheduled, 출처별 실패 건너뜀, `INSERT IGNORE`로 링크 중복 없음, `NEWS_TAG` = `LlmJsonCall.call` + `PromptTemplates.render(NEWS_TAG, {titles, conceptKeys})`, 개념 키 = PUBLISHED 카드 **이름**(`ConceptQueryService.findAllPublishedSummaries`), 목록 밖 키 버림) · `NewsController` `GET /api/news?limit=` (1~50, 기본 20) → 최신순 + 내 분석 개념 겹치는 글 먼저 (`NewsMapper`에서 analyses(deleted_at IS NULL)·analysis_concepts 조인)
4. 테스트: `NewsCollectorTest`(MockRestServiceServer, 중복·실패 출처·200자), `NewsControllerTest`(AC75 정렬·개념 칩). fixture `llm-fixtures/news_tag.json`을 실제 시드 카드 이름으로, 프롬프트 `prompts/news_tag/common.md` 본문 덮어쓰기(자리 `{{titles}}`·`{{conceptKeys}}` 유지, escapeDelimiters)
5. `IntegrationTestBase`에 `"app.news.collect-cron=-"` 한 줄 (공통 파일 → PR에서 @JoonseobKim)
6. FE `/news`·메뉴 항목(AC76, FR-1f가 넣음), 자소서 질문(AC67~69), job-focus(AC70·71: `AnalysisJobFocusService`·`JobFocus*Response`에 evidence·understood·cards·flowUnits)

## 막힌 점 / 결정 필요
- 없음. FR-1e push만 메모리 때문에 미뤘다

## 주의
- Gradle 검증은 한 번에 하나씩. 예약 LLM 파일(LlmStage·LlmSchemas·MockLlmClient·llm-schemas·fixture-provenance)은 FR-1c 소유 — 프롬프트 본문·fixture 내용만 고친다
- FR-1f PR 본문: `Roadmap: FR-1f`, "FR-1e PR 머지 뒤 develop 병합 필요", 공통 파일(application.yml·router/index.js·IntegrationTestBase) @JoonseobKim
- ErrorCode 접두어 `NEWS_`·`COVER_LETTER_`(기존 뒤)·`JOB_`(기존 뒤)
