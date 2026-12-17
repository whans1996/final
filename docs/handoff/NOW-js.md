# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-17 09:59 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-530-people-recommend-active

## 현재 기능

**#530 함께하는 사람 추천 빈 계정 제외** (B 소셜, WP-13b AC18 후속) · 브랜치 `feature/issue-530-people-recommend-active` · 이슈 #530 · Opus/medium

## 진행
- ✅ 12-17 ST-1 B 몫 PR #529 머지. NU-2·AX-1은 spec 승인까지만, 구현 커밋 없음(12-17 09:50 확인)
- ✅ #530 이슈 생성(NU-2 spec 8절이 B로 넘긴 문제, `area:B`). A에게 "NU-2 PR에서 #530을 쓰라"고 알릴 것(PR 본문에도 @멘션)
- ✅ `PeopleApiTest#AC18_인기_채우기는_팔로워도_활동도_없는_빈_계정을_빼고_있는_만큼만_준다` red → green, `PeopleMapper.xml` `findPopular` 조건 추가, 문서·openapi·07 (커밋 9d648268)
- 🟡 `/pr-review`: reviewer 반드시 수정 0, 권장 3건(분석 끝낸 e2e 계정은 여전히 후보라는 문구) 반영 — spec 26행·Mapper 주석·결정로그 12-17 행 고침(미커밋), 이슈 #530 본문 고침. verifier `all` 결과 대기. PR 설명 `.harness/pr-issue-530.md`

## 바로 다음 할 일
1. verifier `all` 통과 확인 → 미커밋 3곳 `docs(WP-13b): 추천 빈 계정 설명 범위 바로잡기 (reviewer)` 커밋 → 사용자 확인 뒤 `git push -u origin feature/issue-530-people-recommend-active` → `gh pr create --base develop --title "fix(WP-13b): 함께하는 사람 추천 인기 채우기에서 빈 계정 제외" --body-file .harness/pr-issue-530.md`
2. `node scripts/codex-review.mjs <PR> --request --wait --status` 백그라운드 → COMPLETE면 사람이 머지(Closes #530)
3. NU-2·AX-1 머지되면 바뀐 화면(SC-04·05·07·08·랜딩)만 다시 찍기(`docker start waycode-shots-mysql` + BE `local,demo`), 03 ERD V69. O-1b 배포 뒤 B 화면 점검 → 12/21 REL-1

## 막힌 점 / 결정 필요
- 없음

## 주의
- BE(8080)는 12-17부터 개발 DB `vibenote`(local, mock)로 떠 있다. 촬영용 Docker MySQL `waycode-shots-mysql`(127.0.0.1:3307, DB `vibenote_shots`, shots/shots-local)는 멈춰 둠(데이터 보존). 다시 찍기 끝나면 `docker rm -f`
- 이 PC MySQL에는 `vibenote\_%` GRANT가 없다 → 새 DB는 Docker MySQL
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출 금지, GMS 키는 시연 때만. Gradle 한 번에 하나. stash pop 금지
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`. `.env`는 사람이 직접 편집. LLM mock
