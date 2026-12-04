# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-04 18:48 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-1-visibility-security

## 현재 기능

**WP-1 공개 범위·보안** · 브랜치 `feature/WP-1-visibility-security` · spec `docs/specs/WP-1-visibility-security.md` APPROVED · 이슈 #356 · PR① 구현 중 (BE)

## 진행
- ✅ AC1·AC2 prod 프로필: `ProdProfileGuard`(@Profile prod, 키·Secure·local·절대 경로), `application-prod.yml`(info 로그, Swagger 끔, `UPLOAD_DIR`)
- ✅ AC3~AC5 공개 GET 6개 비회원 허용(`SecurityConfig` ANALYSIS 블록, `AnalysisViewer`, viewable SQL `#{userId} IS NOT NULL`), 선별 밖 파일은 주인만. 옛 401 기대 테스트 3개·F-28b 테스트를 spec대로 고침
- ✅ AC7 `GET /api/analyses/{id}/visibility/preview` (DONE 아님은 `ANALYSIS_006`로 spec 수정, 009는 파일 설명 전용 메시지)
- ✅ AC9~AC13 BE: V31(share_level, team_project_participants), 참여 PUT/DELETE, share-level PUT, 계산기 masking·HIDDEN 합계 제외, 떠나기·내보내기·탈퇴 때 참여 삭제. 팀 패키지 테스트 통과(남은 2건 고침: `TeamAnalysisApiTest.example()` DETAIL, `TeamShareLevelApiTest` shared_at). 헬퍼는 `TeamProjectTestSupport`로 옮김
- 데모 시드: 데모 팀원 share_level DETAIL

## 바로 다음 할 일
1. BE 전체 2226개 중 3개 실패 → 고침(`AnalysisResultApiTest.AC9_AC10_AC11_토큰이_없으면_볼_수_없는_분석은_404` 404로, `FlywayMigrationTest` 목록에 `team_project_participants`, 팀 DTO 이름 충돌로 `TeamProjectParticipationResponse`로 바꿈). 재실행(실패 3개 + team.* + OpenApi*) 통과 확인 → 커밋 `feat(WP-1): AC1~AC5·AC7·AC9~AC13 BE` (openapi.json 포함) → push
2. FE (새 세션): AC6 `router/routes/analysis.js` `/analyses/:id` requiresAuth 해제 + `AnalysisDetailView.vue` 비회원 UI, AC8 `AnalysisManagePanel.vue` 공개 확인 창 + `fetchVisibilityPreview`, AC14 팀 화면(`TeamProjectView`·`TeamDetailView`·`TeamListView`·`TeamUnderstandingView`), `src/api/teams.js` `joinTeamProject`·`leaveTeamProject`·`updateShareLevel`
3. 그 뒤 contract-checker·ui-verifier, 산출물 ERD(03)·요구사항(01), `/pr-review` (PR①, `Refs #356`)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 공통 파일(`SecurityConfig`·`application-prod.yml`·`ProdProfileGuard`·`R__seed_demo_data.sql`·`SecretRedactor.REDACTED` public)을 고침 → PR에서 @JoonseobKim 멘션
- WP-4는 `.claude/worktrees/wp4`(feature/WP-4-analysis-request)에서 진행 중. V31을 이 브랜치가 씀 → WP-4 마이그레이션은 V32 이후 (PR②는 그 다음 번호)
- WP-2가 `application-prod.yml`에 forward-headers·R16·R20·R26을 더한다
