# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-04 20:36 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-1-visibility-security

## 현재 기능

**WP-1 공개 범위·보안** · 브랜치 `feature/WP-1-visibility-security` · spec `docs/specs/WP-1-visibility-security.md` APPROVED · 이슈 #356 · **PR #374** (PR①, AC1~AC14) Codex ✅ `d4218da`, CI 초록 → 사람이 머지

## 진행
- ✅ `/pr-review`: verifier all, contract-checker 0건, reviewer 반드시 1·권장 2 반영(`09cac8a`·`a73603b`)
- ✅ Codex 1차 P2 2건(AC3·AC13 위반) 이 PR에서 고침 `30a8e6c`: 분석 공개 GET 잘못된 토큰 401(`JwtAuthenticationFilter`·`SecurityConfig.REJECT_INVALID_TOKEN_GET_PATHS`), `TeamProjectView` HIDDEN 본인 표 유지. 다른 공개 GET 확대는 #376(공통)
- ✅ Codex 재리뷰 2회째 COMPLETE `d4218da`. PR 본문 갱신(`gh pr edit`)
- ✅ CI 8개 초록, spec 체크리스트 PR① 칸 완료

## 바로 다음 할 일
1. 사람이 GitHub에서 PR #374 머지 (spec DONE·로드맵 끝 날짜는 PR② 때, PR①은 `Roadmap: WP-1 (일부)`)
2. 머지 뒤 새 세션 `/implement WP-1` PR②: AC15~AC23, Flyway `V32__analysis_share_links.sql`(먼저 `node scripts/next-migration.mjs`), 에러 코드 `ANALYSIS_012`·`ANALYSIS_013`, `Closes #356`

## 막힌 점 / 결정 필요
- 없음

## 주의
- 공통 파일(`SecurityConfig`·`JwtAuthenticationFilter`·`application-prod.yml`·`ProdProfileGuard`·`R__seed_demo_data.sql`·V31·openapi.json) → PR 본문에서 @JoonseobKim 멘션함
- prod 배포에는 `JWT_SECRET`(32바이트 이상)·`UPLOAD_DIR`(절대 경로) 필수 → WP-2 compose에 넣는다
- WP-4는 `.claude/worktrees/wp4`에서 진행 중. V31은 이 브랜치 → WP-4·PR②는 V32 이후
