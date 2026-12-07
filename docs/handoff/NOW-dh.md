# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 11:26 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-10-team-status

## 현재 기능

**WP-10 팀 현황** (12/08 계획, 12/07 앞당김) · 브랜치 `feature/WP-10-team-status` · spec `docs/specs/WP-10-team-status.md` **APPROVED** · #363·#395 흡수

## 진행
- ✅ BE AC1~AC9 (커밋 e0e02c9d): `GET /api/teams/{id}/status`, T7 담당 폴더 확인·`missingPaths`, V46
- ✅ FE AC10~AC16: SC-41 `/teams/:id/status` `TeamStatusView.vue`(+`TeamStatusSummary`·`TeamMemberStatusList`·`OwnershipMap`), SC-23 요약 한 줄·`ConfirmDialog`(#395), SC-29 `missingPaths` 배지, `teamLabels.js` 서울 날짜(N13)
- 필수 끝. 다음은 나중 AC17~AC28 (K5 → P13 → 서랍)

## 바로 다음 할 일
1. K5 AC17~AC19 BE: `ShareTeamAnalysisRequest`에 `openContent`, `TeamMapper.insertTeamAnalysis` content_open, `TeamAnalysisResponse.contentOpen`, `PUT /api/teams/{id}/analyses/{analysisId}` (TEAM_018), `AnalysisMapper.xml` `findViewable`에 content_open 팀 멤버 OR. 테스트 `TeamAnalysisApiTest#WP10_AC17_…`, `AnalysisViewAccessTest#WP10_AC19_…`
2. AC20 FE `TeamAnalysisPicker.vue` 체크·`TeamAnalysisList.vue` 링크·스위치
3. P13 AC21~AC26 (`team_peer_questions`, 알림 `PEER_QUESTION`·`PEER_ANSWER`, TEAM_019~022), 서랍 AC27·AC28 (TEAM_023)

## 막힌 점 / 결정 필요
- 일정: 나중까지 PR 하나면 1.5~2일. 12/08 저녁에 나중이 남으면 WP-10 끝 12/09로 미루고 WP-9 하루 밀지, T2로 넘길지 정한다 (spec 9절)
- 7일 넘은 이슈 제안: #121 → WP-5 흡수, #251 → ST-1, #266 → wontfix (사람 확인)

## 주의
- 팀 멤버 기본 공개 수준은 SUMMARY (V31), 테스트는 DETAIL을 명시. 새 FE 파일은 `tailwindMigration.spec.js` 배열·개수(163)에
- 로컬 `vibenote` DB에 옛 V40·V41 기록 → BE 기동 시 Flyway validate 실패. `flyway_schema_history` 두 행 삭제 또는 DB 재생성
- 레인 wp-4 폴더로 cd하지 않는다. V46은 레인 WP-4 PR②와 겹칠 수 있다 (나중 머지 쪽이 `git mv`로 번호만)
- `ErrorCode`·`NotificationType`(B)·V46·FE 라우터(공통) 고침 → PR에서 @JoonseobKim 멘션
