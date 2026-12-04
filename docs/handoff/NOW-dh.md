# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-04 18:23 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-1-visibility-security

## 현재 기능

**WP-1 공개 범위·보안** · 브랜치 `feature/WP-1-visibility-security` · spec `docs/specs/WP-1-visibility-security.md` **APPROVED 12-04** · 이슈 #356 · PL-1 PR #371 머지됨

## 진행
- ✅ spec 초안: AC23개, PR 2개(PR① 필수 AC1~14: N2·N7·N11·N12 prod 프로필·가드, V2 선별 파일만+공개 전 미리보기, B9 비회원 공개 GET 6개, V1 팀 프로젝트 참여 opt-in, T1 팀 공개 수준 / PR② 나중 AC15~23: B10, P11 비밀 링크+R3, V3~V6)
- ✅ 사용자 결정 4개(모두 추천안) → 결정로그 새 행, 로드맵 132행·점검 문서 76행(T1 설정 화면은 WP-1 팀 상세), 이슈 #356 본문에 PR 나누기
- DB: PR① `V31__team_share_level_participation.sql`(team_members.share_level, team_project_participants), PR② `V32__analysis_share_links.sql`
- ✅ spec 승인 커밋·push (`docs(WP-1): spec 승인`)

## 바로 다음 할 일
1. 새 세션(Opus/high) `/implement WP-1` PR①부터 (아래 2)
2. 순서: `node scripts/next-migration.mjs` 확인 → AC1 `ProdProfileGuardTest` red → `application-prod.yml`·`ProdProfileGuard` → AC3~5 `PublicAnalysisAccessApiTest`(`AnalysisViewer`, `SecurityConfig` ANALYSIS 블록) → AC9~13 팀 → FE
3. 동시 worktree로 `/spec WP-4` (#357) 가능 (B3가 WP-1 B9에 기댐)

## 막힌 점 / 결정 필요
- 사람: SSAFY GMS 이용 조건·강사 명세서 ID 이력(12/08), GCP·DuckDNS·봇 토큰(12/10) — 점검 문서 1.8절

## 주의
- 공통 파일(`SecurityConfig`·`application*.yml`·`UserStatsMapper.xml`·데모 시드)·B 파일(`PostAnalysisAttachment.java`, PR②)을 고치므로 PR에서 @JoonseobKim 멘션
- WP-2가 `application-prod.yml`에 forward-headers·R16·R20·R26을 더한다 (WP-1은 N2·N7·N11·N12만)
- 📥 EV-2 v2 점수는 EV-3(12/15~12/16) · 12/06 /progress, 12/08 중간 점검(동시 세션 수만 정함)
