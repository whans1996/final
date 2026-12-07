# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 11:08 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-10-team-status

## 현재 기능

**WP-10 팀 현황** (12/08 계획, 12/07 앞당김) · 브랜치 `feature/WP-10-team-status` · spec `docs/specs/WP-10-team-status.md` **APPROVED** · #363·#395 흡수

## 진행
- ✅ BE AC1~AC9: `GET /api/teams/{id}/status` (`TeamStatusController`·`TeamStatusService`·`TeamStatusMapper.xml`·`TeamStatusCalculator`), T7 `updateOwnership` 기준 분석 확인·`missingPaths` (`TeamProjectSnapshot`), V46, openapi.json. 테스트 `TeamStatusControllerTest`·`TeamStatusCalculatorTest`·`TeamProjectApiTest#WP10_*` 통과
- ✅ FE(커밋 전): AC15 `teamLabels.js` 서울 날짜(`teamLabels.spec.js`), AC13·AC16 `TeamDetailView.vue` 요약 한 줄·`ConfirmDialog`(`TeamDetailView.spec.js` 41개 통과), `api/teams.js` `fetchTeamStatus`
- 진행 중: AC14 SC-29 `TeamProjectView.vue` 내 담당 폴더 칩 `missingPaths` 배지

## 바로 다음 할 일
1. AC14: `TeamProjectView.vue` `data-role="owned-paths"` 칩에 `me.missingPaths` 포함이면 `BaseBadge` "지금 분석에 없는 폴더예요" + `TeamProjectView.spec.js` 테스트
2. AC10~AC12: 라우트 `/teams/:id(\d+)/status` (`router/routes/team.js`), `views/team/TeamStatusView.vue`, `components/team/TeamStatusSummary.vue`·`TeamMemberStatusList.vue`·`OwnershipMap.vue` + `TeamStatusView.spec.js`·`OwnershipMap.spec.js`
3. 그다음 나중 AC17~AC28 (K5 → P13 → 서랍)

## 막힌 점 / 결정 필요
- 일정: 나중까지 PR 하나면 1.5~2일. 12/08 저녁에 나중이 남으면 WP-10 끝 12/09로 미루고 WP-9 하루 밀지, T2로 넘길지 정한다 (spec 9절)
- 7일 넘은 이슈 제안: #121 → WP-5 흡수, #251 → ST-1, #266 → wontfix (사람 확인)

## 주의
- 팀 멤버 기본 공개 수준은 SUMMARY (V31). 테스트에서 DETAIL을 기대하면 `shareLevel(team, u, "DETAIL")`을 명시
- 로컬 `vibenote` DB에 옛 V40·V41 기록 → BE 기동 시 Flyway validate 실패. `flyway_schema_history` 두 행 삭제 또는 DB 재생성
- 레인 wp-4 폴더로 cd하지 않는다. V46은 레인 WP-4 PR②와 겹칠 수 있다 (나중 머지 쪽이 `git mv`로 번호만)
- `ErrorCode`·`NotificationType`(B)·V46(공통) 고침 → PR에서 @JoonseobKim 멘션
