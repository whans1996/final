# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-04 18:59 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-1-visibility-security

## 현재 기능

**WP-1 공개 범위·보안** · 브랜치 `feature/WP-1-visibility-security` · spec `docs/specs/WP-1-visibility-security.md` APPROVED · 이슈 #356 · PR① BE 커밋 `882858c` push됨, FE 남음

## 진행
- ✅ AC1·AC2 prod 프로필: `ProdProfileGuard`, `application-prod.yml`
- ✅ AC3~AC5 비회원 공개 GET 6개(`SecurityConfig`, `AnalysisViewer`), 선별 밖 파일은 주인만
- ✅ AC7 `GET /api/analyses/{id}/visibility/preview` (DONE 아님 `ANALYSIS_006`, spec 고침)
- ✅ AC9~AC13 BE: V31, `PUT/DELETE /api/teams/{id}/projects/{projectId}/participation`(`TeamProjectParticipationResponse`), `PUT /api/teams/{id}/members/me/share-level`, `TeamDetailResponse.myShareLevel`, `TeamProjectMeResponse.participating`, 멤버 행 `shareLevel`

## 바로 다음 할 일
1. (완료) BE push·작업로그
2. FE (새 세션, Opus/high `/implement WP-1`): AC6 `router/routes/analysis.js` `/analyses/:id` `requiresAuth` 제거 + `AnalysisDetailView.vue` 비회원(관리 패널·흐름 생성·파일 설명 요청·퀴즈 버튼 숨김, 가입 안내 띠, 404 "볼 수 없는 분석이에요"+로그인, 흐름 단계 `ANALYSIS_001` "공개 범위 밖 파일이에요"), 테스트 `views/__tests__/AnalysisDetailView.guest.spec.js`·router 가드 spec
3. AC8 `src/api/analyses.js` `fetchVisibilityPreview(id)` + `components/analysis/AnalysisManagePanel.vue` 공개 확인 창(`ConfirmDialog`), `AnalysisManagePanel.spec.js#AC8`
4. AC14 `src/api/teams.js` `joinTeamProject`·`leaveTeamProject`·`updateShareLevel`, `TeamListView`(가입 안내 문구)·`TeamDetailView`(라디오 3개)·`TeamProjectView`/`TeamProjectMembersTable`("내 분석 연결" 확인, "합계만 공개"/"비공개")·`TeamUnderstandingView`/`MemberUnderstandingTable`
5. contract-checker·ui-verifier, 산출물 ERD(03)·요구사항(01), `/pr-review` (PR①, `Refs #356`, @JoonseobKim)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 공통 파일(`SecurityConfig`·`application-prod.yml`·`ProdProfileGuard`·`R__seed_demo_data.sql`·`SecretRedactor.REDACTED` public)을 고침 → PR에서 @JoonseobKim 멘션
- WP-4는 `.claude/worktrees/wp4`(feature/WP-4-analysis-request)에서 진행 중. V31은 이 브랜치가 씀 → WP-4·PR②는 V32 이후
