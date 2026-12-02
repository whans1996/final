# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 10:28 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/T-1a-team-project

## 현재 기능

**T-1a 팀 프로젝트** · 브랜치 `feature/T-1a-team-project` · spec `docs/specs/T-1a-team-project.md` APPROVED (12-02) · 로드맵 T-1a 12/02~12/05 · #201·#203 흡수

## 진행
- ✅ spec 승인 커밋 + 문서 동기화 (로드맵·WBS·간트 T-1a/T-1b, 기획서, 결정로그 12-02)
- ✅ BE AC1~AC11 green, 커밋 `e8bb537` (아직 push 안 함)
- 🟡 FE 전부 작성, 미커밋: `api/teams.js` 5개, `utils/folderTree.js`, `TeamProjectList`·`OwnershipPicker`·`TeamProjectMembersTable`·`TeamProjectView`(SC-29, route `team-project`), `ModuleUnderstandingBars` Tailwind+`linkFor`, FilesTab `focusLayer`(AC15), RequestView `?sourceUrl=`(AC16), `TeamAnalysisPicker` #201, `challenge/labels.js` `criterion`+ChallengeDetailView(#203), TeamDetailView Tailwind·useLatestRequest·삭제 문구, 테스트 6개 파일 + latestRequestAdoption 목록
- ✅ 산출물 미커밋: 03 ERD(V22 두 테이블), 06 SC-23·SC-29, 01 T-1a 행, conventions TEAM_014~016, CODEOWNERS folderTree
- 🟡 `node scripts/verify.mjs fe --fix` 실행 중 (verifier)

## 바로 다음 할 일
1. verify fe 실패 고치기 (의심: `TeamProjectView.spec.js` href 쿼리 인코딩·`levelLabel` '입문', `TeamDetailView.spec.js` 새 영역) → FE+문서 커밋 `feat(T-1a): 팀 프로젝트 FE·#201·#203 (AC12~AC19)` → push
2. contract-checker (spec 3절 ↔ openapi.json ↔ `api/teams.js`) → BE local + `npm run dev` 띄워 ui-verifier (SC-23·SC-29, 375px, 다크) → spec 체크리스트·#250 칸(TeamDetailView·TeamAnalysisPicker) 체크
3. `/pr-review` (Closes #201 #203, Roadmap: T-1a, @JoonseobKim 멘션: V22·ErrorCode)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 이 PC는 oxlint가 Docker로 돈다 (지금 Docker 켜짐)
- AC18 참여 패널은 목표 문구가 없어 상세 목표 칸에만 기준 한 줄 (spec 문구 고침)
