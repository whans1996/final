# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 12:39 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-10-team-status

## 현재 기능

**WP-10 팀 현황** (12/08 계획, 12/07 앞당김) · 브랜치 `feature/WP-10-team-status` · spec `docs/specs/WP-10-team-status.md` **APPROVED** · #363·#395 흡수

## 진행
- ✅ 필수 AC1~AC16 (e0e02c9d BE, b943d599 FE)
- ✅ 나중 AC17~AC28: K5·P13 BE(7169bda4), 질문 탭(ea7c62ce), 서랍(1e463f9a)
- ✅ contract-checker 1건(공유 응답 openContent)·산출물 01·03·06·07 (d6458918). ⏳ push 재시도 중 (첫 시도는 동시 Gradle로 heap 부족)

## 바로 다음 할 일
1. push 성공 확인 (실패면 로그 `.harness/logs/verify-*` 마지막 파일의 FAILED 원인 확인, 환경 문제면 다른 Gradle 없이 재시도)
2. ui-verifier: BE(local)·FE 띄워 SC-41(7·30일, 프로젝트, 질문 탭, 서랍 데스크톱·모바일)·SC-23·SC-29. 로컬 DB에 옛 V40·V41 기록이 있으면 `flyway_schema_history` 정리. 스크린샷 `docs/산출물/screens/WP-10-*` → 06 SC-41 절에 표
3. `node scripts/export-schema.mjs`(Docker)로 Schema.sql 갱신 → `/pr-review` (Roadmap: WP-10, Closes #363 #395, @JoonseobKim: ErrorCode·NotificationType·V46·라우터·NotificationSettingsSection·notificationIcons)

## 막힌 점 / 결정 필요
- 일정: 12/08 저녁에 나중이 남으면 WP-10 끝 12/09로 미루고 WP-9 하루 밀지, T2로 넘길지 정한다 (spec 9절)
- 7일 넘은 이슈 제안: #121 → WP-5 흡수, #251 → ST-1, #266 → wontfix (사람 확인)

## 주의
- 팀 테스트는 `@Transactional`이라 jdbc로 바꾼 뒤 같은 GET을 다시 하면 MyBatis 세션 캐시가 앞 결과를 준다 → 서비스로 바꾸거나 `SqlSessionTemplate.clearCache()`
- 팀 멤버 기본 공개 수준은 SUMMARY (V31), 테스트는 DETAIL 명시. 새 FE 파일은 `tailwindMigration.spec.js` 배열·개수(165)에
- 레인 wp-4 폴더로 cd 금지. V46은 레인 WP-4 PR②와 겹칠 수 있다 (나중 머지 쪽이 `git mv`)
- `ErrorCode`·`NotificationType`(B)·V46·FE 라우터(공통) 고침 → PR에서 @JoonseobKim 멘션
