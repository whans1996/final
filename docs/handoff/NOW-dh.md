# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 10:16 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/T-1a-team-project

## 현재 기능

**T-1a 팀 프로젝트** · 브랜치 `feature/T-1a-team-project` · spec `docs/specs/T-1a-team-project.md` APPROVED (12-02) · 로드맵 T-1a 12/02~12/05 · #201·#203 흡수

## 진행
- ✅ spec 승인 커밋 + 문서 동기화 (로드맵·WBS·간트 T-1a/T-1b, 기획서, 결정로그 12-02)
- ✅ BE AC1~AC11 green: V22 `team_projects`·`team_project_ownerships`, `TeamProjectController/Service/Mapper(.xml)`, `OwnershipPaths`, `TeamProjectUnderstandingCalculator`, TEAM_014~016, TeamService 탈퇴·내보내기·회원 탈퇴 정리, `GET /api/analyses` `hasQuiz`, openapi.json
- 🟡 FE 작성 중 (커밋 전): `api/teams.js` 5개, `utils/folderTree.js`+spec, `TeamProjectList`·`OwnershipPicker`·`TeamProjectMembersTable`·`TeamProjectView`(SC-29, route `team-project`), `ModuleUnderstandingBars` Tailwind+linkFor, FilesTab `focusLayer`, RequestView `?sourceUrl=`, `TeamAnalysisPicker` #201(+spec)

## 바로 다음 할 일
1. #203: `components/challenge/labels.js` `GOAL_TYPES[].criterion` → `ChallengeDetailView.vue:91` 목표 아래 한 줄(참여 패널도) / TeamDetailView 삭제 문구 바꾸기 + Tailwind·`useLatestRequest`로 옮기고 `TeamProjectList` 넣기
2. FE 테스트: `TeamProjectList.spec.js`·`TeamProjectView.spec.js`·`OwnershipPicker.spec.js`·FilesTab AC15·RequestView AC16·TeamDetailView 문구 → `node scripts/verify.mjs fe` (Docker 켜기)
3. contract-checker → ui-verifier → 산출물(03 ERD·06 SC-29·01·conventions TEAM_014~016) → `/pr-review`

## 막힌 점 / 결정 필요
- 없음

## 주의
- 이 PC는 oxlint가 Docker로 돈다 → FE 커밋 전 Docker Desktop 켜기
- 공통 파일: V22 마이그레이션, ErrorCode → PR에서 @JoonseobKim 멘션
