# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 10:29 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-10-team-status

## 현재 기능

**WP-10 팀 현황** (12/08 계획, 12/07 앞당김) · 브랜치 `feature/WP-10-team-status` (develop 기준, 아직 push 안 함) · #395 흡수 예정

## 진행
- ✅ PR #414(진행현황 W3·중간 점검) 12/07 머지 → develop pull
- ✅ 첫 커밋 ca3f0605: #412 B 수락 반영(로드맵 WP-7b·넘겨주기, WBS, 기획서 7.8절 39, WP-7 spec, 진행현황, 결정로그 12-07 행) + 지운 원격 `feature/WP-8-job`에만 있던 12-06 02:14 작업로그 항목 복구
- ✅ 원격 `feature/WP-4-analysis-request-pr2`·`feature/WP-8-job` 삭제, 로컬 옛 WP-4 브랜치 2개 삭제(모두 develop에 있음)
- ✅ 레인 wp-4 띄움: `feature/WP-4-analysis-request-pr2`(develop 새로) · BE :8081 · FE :5174 · NOW `NOW-dh.wp-4.md` · PR② AC18~AC26은 그 세션이 한다
- 🟡 `/spec WP-10` 시작 전

## 바로 다음 할 일
1. `/spec WP-10`: 로드맵 WP-10 행(팀원 현황 화면 — 담당 지도·멤버 행·주간 요약, 순위 없음, K5, N13, T7, P13 피어 면접) + #395(팀 상세 넘기기·떠나기·내보내기 확인 → `ConfirmDialog`) + `docs/점검/2026-12-04-확장계획.md`의 해당 코드 정의를 읽고 `docs/specs/WP-10-team-status.md` 작성 → 사람 승인
2. 승인 뒤 첫 push는 `git push -u origin feature/WP-10-team-status`
3. 사람: GMS 키 12/09 18:00 만료 재발급 확인

## 막힌 점 / 결정 필요
- 7일 넘은 이슈 제안: #121 → WP-5 흡수, #251 → ST-1, #266 → wontfix (사람 확인)

## 주의
- 로컬 `vibenote` DB에 옛 V40·V41 기록 → BE 기동 시 Flyway validate 실패. `flyway_schema_history` 두 행 삭제 또는 DB 재생성
- 레인 wp-4 폴더로 cd하지 않는다. 레인 DB `vibenote_wp_4`는 `GRANT ... vibenote\_%` 필요(PC마다 1회)
