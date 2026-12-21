# NOW — 김동환 동시 세션 레인 `fr-1e`

> 레인 `fr-1e`(worktree `.claude/worktrees/fr-1e`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-22 05:44 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/FR-1f-cover-job-news

## 현재 기능

**FR-1f** 자소서·공고·뉴스 · 브랜치 `feature/FR-1f-cover-job-news` (FR-1e 끝에서 분기) · 레인 `fr-1e`(이름 그대로, BE :8085 · FE :5178) · spec `docs/specs/FR-1-flow-redesign.md` 2.6절 AC67~AC77, 0절 계약(0.3 `COVER_LETTER_QUESTION`·`NEWS_TAG`, 0.5 API, 0.6 파일 소유) · 마이그레이션 **V83**

## 진행
- FR-1e PR #595: CI 8개 ✅·Codex ✅ 8bd9c91 → **사람 머지 대기** (Squash). 머지되면 이 브랜치에 `git merge origin/develop`
- ✅ AC72·AC73: `data/datasets.json` DS-12 Hacker News API·DS-13 기술블로그 RSS 5곳, `09-데이터셋.md` 절·변경 이력, DS-11·WP-8 키 조건 재확인
- ⬜ AC74 수집(3시간, HN+RSS/Atom, `NEWS_TAG`)·AC75 `GET /api/news`·AC76 `/news` 화면
- ⬜ AC67~AC69 자소서 → 면접 질문 3개·consistency·3방향 표, AC70·AC71 job-focus 넓히기. AC77 [나중]

## 바로 다음 할 일
1. V83 `V83__fr1f_news_cover_letter_questions.sql`: `news_items(id, source, url UNIQUE, title, excerpt, published_at, concept_keys JSON, created_at)` + `interview_questions.cover_letter_id BIGINT NULL`
2. BE `news/*`(새): `NewsProperties`(`news.enabled`·`collect-cron` 3h·피드 목록), `NewsFeedReader`(RSS·Atom 파싱, DTD 끔, 200자), `HackerNewsClient`, `NewsCollector`(@Scheduled, 중복 링크 무시, `NEWS_TAG` 개념 키), `NewsController` `GET /api/news?limit=` → 테스트 `NewsCollectorTest`(MockRestServiceServer)·`NewsControllerTest`
3. FE `api/news.js`, `router/routes/news.js` `/news`, `components/news/*`
4. 자소서 질문 `POST /api/cover-letters/{id}/interview-questions` (`CoverLetterInterviewTest`), job-focus 확장 (`JobFocusTest`)

## 막힌 점 / 결정 필요
- 없음

## 주의
- Gradle 검증은 한 번에 하나씩. 예약 LLM 파일(LlmStage·LlmSchemas·MockLlmClient)은 FR-1c 소유 — 프롬프트 본문·fixture만 고친다
- 메뉴 자리(`/news`)는 B에 요청 (PR에서 @JoonseobKim). ErrorCode `NEWS_`·`COVER_LETTER_`·`JOB_` 뒤 번호
