# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-06 11:58 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-7-learning-loop

## 현재 기능

**WP-7 학습 루프** (#361) · 브랜치 `feature/WP-7-learning-loop` (develop 기준, 아직 커밋·push 없음) · spec `docs/specs/WP-7-learning-loop.md` **DRAFT — 사람 승인 대기** · 로드맵 12/07~12/08 · Opus/high

## 진행
- ✅ WP-8 PR #397 머지(12/06), develop 최신화, FE `npm ci`
- ✅ 레인 wp4 세션을 띄움 (WP-4는 그 레인이 이어 감. 레인 브랜치가 12/04 시점이라 그 세션이 wip 커밋 → develop 병합 → `lane.mjs init`부터)
- ✅ WP-7 spec 초안: AC37개(필수: AC1~5·9~11·14·15·26·34~36), 사용자 결정 8건(1.1절) → 결정로그 12-06 행, 로드맵 WP-7·WP-10 행, #395 흡수처(WP-10) 이슈 본문

## 바로 다음 할 일
1. 사람이 spec 승인 → 헤더 `APPROVED`·승인 칸 → `docs(WP-7): spec 승인` 커밋(spec·결정로그·로드맵·NOW) → `git push -u origin feature/WP-7-learning-loop`
2. #361 이슈 본문에 spec 링크·필수/나중 구분 추가
3. `/clear` 후 `/implement WP-7` — 필수부터: V40 마이그레이션(`next-migration.mjs` 재확인) → `ReviewScheduleTest`(단계 계산) → `ReviewGradeTest#WP7_AC1_*` red

## 막힌 점 / 결정 필요
- spec 9절: 범위(필수 하루 + 나중 18개·카드 80장 3~4일) vs 일정 이틀 → 12/08 중간 점검에서 이어 갈 방식 결정

## 주의
- WP-4 레인과 겹칠 수 있는 파일: 대시보드(`DashboardView.vue`), 로드맵·결정로그 행, 마이그레이션 번호(V40), openapi.json → 나중 PR이 `git merge origin/develop`
- `ScoreCountUp`(퀴즈 점수 카운터)는 WP-12a 금지 목록 위반 → AC15에서 제거
- 토스트 공통 부품이 없어 U9 되돌리기는 항목 자리 인라인으로 (B 공통 부품을 새로 만들지 않음)
