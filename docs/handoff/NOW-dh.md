# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-04 20:58 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-1-visibility-security

## 현재 기능

**WP-1 공개 범위·보안 PR②** (AC15~AC23) · 브랜치 `feature/WP-1-visibility-security`(PR① #374 머지 12/04, 같은 브랜치 재사용) · spec `docs/specs/WP-1-visibility-security.md` APPROVED · 이슈 #356

## 진행
- ✅ BE AC16~AC18 비밀 링크: V32 `analysis_share_links`, `analysis/share/`(ShareTokens·Mapper·Service·Controller), `AnalysisViewer.shareTokenHash`, viewable SQL 링크 분기, `ANALYSIS_012`·`013`, `/api/share-links/current` 공개 — `ShareLinkApiTest`·`ShareLinkAccessApiTest` 9개 green
- ✅ BE AC21 `UserStatsMapper` publicOnly, AC22 `PostAnalysisAttachment.id` Long·null(PostDetailApiTest 3곳 기대값 변경), AC23 프롬프트 3개 규칙 + `ConceptPromptRuleTest`·`AdminConceptApiTest#AC23`
- ✅ FE AC19 `api/shareToken.js`+http 인터셉터·`SharedLinkView`(/shared), AC20 `AnalysisShareLinks.vue`·공유 범위 3단계, AC15 비공개 확인 창·목록 재조회 테스트, AC22 첨부 id null, AC23 `TeamAnalysisPicker` 안내 — 단위 테스트 green
- 🔄 BE 전체 검증(`verify.mjs be --fix`, openapi.json 재생성) 진행 중, 아직 커밋 전

## 바로 다음 할 일
1. `node scripts/verify.mjs be`·`fe` 통과 확인 → `docs/api/openapi.json` 포함 커밋 `feat(WP-1): AC15~AC23 …` → `git push -u origin feature/WP-1-visibility-security`
2. contract-checker(비밀 링크 4개 API·stats·첨부), ui-verifier(분석 상세 관리 패널·/shared·비회원 링크 열람)
3. spec 4절·7절 갱신(테스트 위치: 공유 링크 테스트는 `analysis/` 패키지, AC23 안내는 고르기 상자), 산출물 ERD 03·요구사항 01·화면 설계서 → `/pr-review`

## 막힌 점 / 결정 필요
- 없음

## 주의
- 공통 파일: `SecurityConfig`(PUBLIC_GET `/api/share-links/current`), `http.js`(X-Share-Token 인터셉터), `ErrorCode`, V32, `FlywayMigrationTest`, `tailwindMigration.spec.js`, B 파일 `PostAnalysisAttachment`·`PostDetailApiTest`·`PostAttachment.vue`·`posts.js`·`UserController`·`UserStatsMapper` → PR 본문 @JoonseobKim 멘션
- WP-4는 `.claude/worktrees/wp4`. V32는 이 브랜치 → WP-4는 V33 이후
