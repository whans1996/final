# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-04 19:12 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-1-visibility-security

## 현재 기능

**WP-1 공개 범위·보안** · 브랜치 `feature/WP-1-visibility-security` · spec `docs/specs/WP-1-visibility-security.md` APPROVED · 이슈 #356 · PR① BE `882858c` push됨, FE 진행 중

## 진행
- ✅ BE AC1~AC5·AC7·AC9~AC13 (`882858c`)
- ✅ AC6 FE: `/analyses/:id` requiresAuth 해제, `AnalysisDetailView` 비회원 모드(상세 1회·가입 안내 띠·404 로그인 버튼), 남·비회원 `ANALYSIS_001` "공개 범위 밖 파일이에요"(`AnalysisFilesTab`), 남에게 선별 밖 목록 숨김. 테스트 `AnalysisDetailView.guest.spec.js`
- ⬜ AC8 공개 확인 창, AC14 팀 화면

## 바로 다음 할 일
1. AC8 `src/api/analyses.js` `fetchVisibilityPreview(id)` + `components/analysis/AnalysisManagePanel.vue` 공개 확인 창(`ConfirmDialog`), 테스트 `AnalysisManagePanel.spec.js#AC8`
2. AC14 `src/api/teams.js` `joinTeamProject`·`leaveTeamProject`·`updateShareLevel`, `TeamListView`(가입 안내 문구)·`TeamDetailView`(라디오 3개)·`TeamProjectView`/`TeamProjectMembersTable`("내 분석 연결" 확인, "합계만 공개"/"비공개")·`TeamUnderstandingView`/`MemberUnderstandingTable`
3. contract-checker·ui-verifier, 산출물 ERD(03)·요구사항(01), spec 체크리스트, `/pr-review` (PR①, `Refs #356`, @JoonseobKim)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 공통 파일(`SecurityConfig`·`application-prod.yml`·`ProdProfileGuard`·`R__seed_demo_data.sql`·`SecretRedactor.REDACTED` public)을 고침 → PR에서 @JoonseobKim 멘션
- 기존 테스트 2개를 spec 변경에 맞춰 고침: `AnalysisDetailView.spec.js` AC15 가드(비회원 허용), `AnalysisFilesTab.spec.js` AC15(주인 기준 mine:true)
- WP-4는 `.claude/worktrees/wp4`(feature/WP-4-analysis-request)에서 진행 중. V31은 이 브랜치가 씀 → WP-4·PR②는 V32 이후
