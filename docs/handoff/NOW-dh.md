# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 09:49 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/T-1a-team-project

## 현재 기능

**T-1a 팀 프로젝트** · 브랜치 `feature/T-1a-team-project` · spec `docs/specs/T-1a-team-project.md` **APPROVED (12-02)** · 로드맵 T-1a 12/02~12/05 (T-1b NOT_MINE 12/06~12/08) · #201·#203 흡수

## 진행
- ✅ 결정 4개 (12-02): 팀원이 각자 내 분석 · F-20b 공유 유지 + #201 · NOT_MINE은 T-1b(프롬프트에 담당 폴더) · T-1a/T-1b 분리
- ✅ spec 승인 커밋 + 문서 동기화 (로드맵·WBS·간트 T-1a/T-1b, 기획서 7.4a·7.4b, 결정로그 12-02, I-1a·P-1a·P-1b·L-1c spec 범위 밖 문구, #201·#203 댓글)
- 🟡 `/implement T-1a` 시작

## 바로 다음 할 일
1. `node scripts/next-migration.mjs` 확인 → `V22__team_projects.sql` (spec 4절 DDL)
2. `TeamProjectControllerTest` AC1~AC11 red → `TeamProjectController`·`TeamProjectService`·`TeamProjectMapper(.xml)`·`OwnershipPaths`·`TeamProjectUnderstandingCalculator` → `AnalysisSummaryResponse.hasQuiz`(AC10) → TeamService leave·removeMember·removeAllOf에 담당 폴더 삭제(AC9)
3. FE: `api/teams.js` 함수 5개 → `TeamProjectList`·`TeamProjectView`(SC-29)·`OwnershipPicker`·`utils/folderTree.js` → `?layer=`·`?sourceUrl=` → #201 `TeamAnalysisPicker` → #203 `labels.js criterion`·팀 삭제 문구

## 막힌 점 / 결정 필요
- 없음

## 주의
- 김준섭이 `feature/EV-1r-v1-regrade`에서 EV-1r 사전 작업 중 (12-02)
- 이 PC는 oxlint가 Docker로 돈다 → FE 커밋 전 Docker Desktop 켜기
