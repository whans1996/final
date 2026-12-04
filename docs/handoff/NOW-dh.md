# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-04 21:22 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-1-visibility-security

## 현재 기능

**WP-1 공개 범위·보안 PR②** (AC15~AC23) · 브랜치 `feature/WP-1-visibility-security`(PR① #374 머지 12/04, 같은 브랜치 재사용) · spec `docs/specs/WP-1-visibility-security.md` APPROVED · 이슈 #356

## 진행
- ✅ BE AC16~AC18 비밀 링크: V32 `analysis_share_links`, `analysis/share/`(ShareTokens·Mapper·Service·Controller), `AnalysisViewer.shareTokenHash`, viewable SQL 링크 분기, `ANALYSIS_012`·`013`, `/api/share-links/current` 공개 — `ShareLinkApiTest`·`ShareLinkAccessApiTest` 9개 green
- ✅ BE AC21 `UserStatsMapper` publicOnly, AC22 `PostAnalysisAttachment.id` Long·null(PostDetailApiTest 3곳 기대값 변경), AC23 프롬프트 3개 규칙 + `ConceptPromptRuleTest`·`AdminConceptApiTest#AC23`
- ✅ FE AC19 `api/shareToken.js`+http 인터셉터·`SharedLinkView`(/shared), AC20 `AnalysisShareLinks.vue`·공유 범위 3단계, AC15 비공개 확인 창·목록 재조회 테스트, AC22 첨부 id null, AC23 `TeamAnalysisPicker` 안내 — 단위 테스트 green
- ✅ 커밋 `a617fae` (AC15~AC23, pre-push 전체 검증 통과) · `469c154` 산출물 ERD 03·요구사항 01·화면 설계서 06(SC-32 /shared), contract-checker 불일치 0건(경미 1건 반영: 응답 required)
- ✅ ui-verifier 통과(기능 문제 0건): 주인 `/analyses/45` 공유 범위·비밀 링크, 비회원 `/shared#토큰` → 분석 열람(최종 URL·요청 어디에도 토큰 없음), 취소 링크 안내, 토큰 없음 404 안내, 데스크톱·모바일. 스크린샷 `.harness/screens/wp1_*`·`*_analyses_45.png`. 점검 데이터: 로컬 회원 wp1ui@local.test, 분석 45
- ✅ origin/develop 13커밋 자동 병합 `d92a135` (V32 충돌 없음)

## 바로 다음 할 일
1. 새 세션 `/pr-review`: verifier all → reviewer → PR 생성 (본문 `Roadmap: WP-1`, `Closes #356`, 공통·B 파일 @JoonseobKim 멘션). 산출물 06 스크린샷이 필요하면 `.harness/screens/wp1_*`를 `docs/산출물/screens/SC-07-share-*`·`SC-32-*`로 옮겨 쓴다

## 막힌 점 / 결정 필요
- 없음

## 주의
- 공통 파일: `SecurityConfig`(PUBLIC_GET `/api/share-links/current`), `http.js`(X-Share-Token 인터셉터), `ErrorCode`, V32, `FlywayMigrationTest`, `tailwindMigration.spec.js`, B 파일 `PostAnalysisAttachment`·`PostDetailApiTest`·`PostAttachment.vue`·`posts.js`·`UserController`·`UserStatsMapper` → PR 본문 @JoonseobKim 멘션
- WP-4는 `.claude/worktrees/wp4`. V32는 이 브랜치 → WP-4는 V33 이후
