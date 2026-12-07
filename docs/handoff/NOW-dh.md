# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 11:59 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-10-team-status

## 현재 기능

**WP-10 팀 현황** (12/08 계획, 12/07 앞당김) · 브랜치 `feature/WP-10-team-status` · spec `docs/specs/WP-10-team-status.md` **APPROVED** · #363·#395 흡수

## 진행
- ✅ 필수 AC1~AC16 (e0e02c9d BE, b943d599 FE, push 완료)
- ✅ K5 AC17~AC20: `PUT /api/teams/{id}/analyses/{analysisId}`(TEAM_018), `AnalysisMapper.xml` viewable에 content_open 팀 멤버 OR, FE 공유 체크·"분석 보기"·스위치
- ✅ P13 BE AC21~AC25: `TeamPeerQuestionController`·`Service`·`Mapper`, TEAM_019~022, 알림 `PEER_QUESTION`·`PEER_ANSWER`, `TeamService` 떠나기·내보내기·탈퇴 정리

## 바로 다음 할 일
1. P13 FE AC26: `api/teams.js` `createPeerQuestion`·`fetchPeerQuestions(box)`·`answerPeerQuestion`·`deletePeerQuestion`, `components/team/PeerQuestionPanel.vue`(받은·보낸, 답 2000자)·`PeerQuestionForm.vue`, `TeamStatusView.vue` 탭(`?tab=questions`, BaseTabs), `OwnershipMap.vue` 폴더 "이 폴더 담당자에게 질문하기". 알림 라벨 `NotificationSettingsSection.vue` LABELS·`notificationIcons.js`(B 파일, 한 줄씩)
2. 서랍 AC27·AC28: `GET /api/teams/{id}/members/{userId}/status`(TEAM_023), `MemberStatusDrawer.vue`
3. 마무리: conventions.md TEAM 표(018~023), contract-checker, ui-verifier, 산출물 01·03·06·07, /pr-review

## 막힌 점 / 결정 필요
- 일정: 12/08 저녁에 나중이 남으면 WP-10 끝 12/09로 미루고 WP-9 하루 밀지, T2로 넘길지 정한다 (spec 9절)
- 7일 넘은 이슈 제안: #121 → WP-5 흡수, #251 → ST-1, #266 → wontfix (사람 확인)

## 주의
- 팀 테스트는 `@Transactional`이라 jdbc로 바꾼 뒤 같은 GET을 다시 하면 MyBatis 세션 캐시가 앞 결과를 준다 → 서비스로 바꾸거나 `SqlSessionTemplate.clearCache()`
- 팀 멤버 기본 공개 수준은 SUMMARY (V31), 테스트는 DETAIL 명시. 새 FE 파일은 `tailwindMigration.spec.js` 배열·개수(163)에
- 로컬 `vibenote` DB에 옛 V40·V41 기록 → BE 기동 시 Flyway validate 실패
- 레인 wp-4 폴더로 cd 금지. V46은 레인 WP-4 PR②와 겹칠 수 있다 (나중 머지 쪽이 `git mv`)
- `ErrorCode`·`NotificationType`(B)·V46·FE 라우터(공통) 고침 → PR에서 @JoonseobKim 멘션
