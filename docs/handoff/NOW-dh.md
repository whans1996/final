# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-04 19:21 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-1-visibility-security

## 현재 기능

**WP-1 공개 범위·보안** · 브랜치 `feature/WP-1-visibility-security` · spec `docs/specs/WP-1-visibility-security.md` APPROVED · 이슈 #356 · PR① AC1~AC14 구현 끝, 마무리(검사·산출물·PR) 남음

## 진행
- ✅ BE AC1~AC5·AC7·AC9~AC13 (`882858c`)
- ✅ AC6 비회원 분석 상세(`AnalysisDetailView` 상세 1회·가입 안내·404 로그인, `AnalysisFilesTab` "공개 범위 밖 파일이에요")
- ✅ AC8 `AnalysisManagePanel` 공개 확인 창(`fetchVisibilityPreview`)
- ✅ AC14 `teams.js` `joinTeamProject`·`leaveTeamProject`·`updateShareLevel`, `TeamShareLevelPicker`(팀 상세), `TeamProjectView` "내 분석 연결" 스위치·확인 창, 두 멤버 표 `restrictedLabel`("합계만 공개"/"비공개"), `TeamListView` 가입 안내. FE 전체 통과

## 바로 다음 할 일
1. contract-checker(spec 3절 ↔ openapi ↔ `src/api/analyses.js`·`teams.js`)
2. ui-verifier: BE local + FE dev 띄우고 `/analyses/:id`(비회원·주인 공개 확인 창), `/teams/:id`, `/teams/:id/projects/:pid` 데스크톱·모바일
3. 산출물 ERD(03, `team_members.share_level`·`team_project_participants`)·요구사항(01)·화면 설계서 반영
4. `/pr-review` (PR①, `Roadmap: WP-1`, `Refs #356`, @JoonseobKim 멘션)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 공통 파일(`SecurityConfig`·`application-prod.yml`·`ProdProfileGuard`·`R__seed_demo_data.sql`·`SecretRedactor.REDACTED` public, FE `tailwindMigration.spec.js` 목록 +1)을 고침 → PR에서 @JoonseobKim 멘션
- spec 변경으로 고친 기존 테스트: `AnalysisDetailView.spec` AC15 가드, `AnalysisFilesTab.spec` AC15(mine:true), `AnalysisManagePanel.spec` AC13 공개 켜기→끄기·안내 문구, `TeamProjectView.spec` 고정값 `me.participating: true`
- 연결 안 한 본인은 서버가 `me.analysis` null을 준다 → "내 상태"는 `participating`으로 먼저 가른다
- WP-4는 `.claude/worktrees/wp4`(feature/WP-4-analysis-request)에서 진행 중. V31은 이 브랜치가 씀 → WP-4·PR②는 V32 이후
