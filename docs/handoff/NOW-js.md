# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 16:43 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-285-demo-clock

## 현재 기능

**#285 DemoDataTest 시계 고정** (DS-09 후속, area:B) · spec 없음(이슈) · 브랜치 `feature/issue-285-demo-clock` · DS-09는 PR #284로 11/30 머지 완료(로드맵 날짜 그대로)

## 진행

- ✅ `DemoDataTest`에 `@TestBean Clock`(2026-12-24 10:00 KST) + AC11에서 `status=ONGOING` total 1도 확인
- ✅ red 확인: 2027-01-02로 두면 ENDED total 2로 실패 → 12/24로 green (8 통과, AC7 공용 DB 검사는 단독 실행 시 건너뜀)
- ✅ 커밋 `ab1ac21` (테스트만, 시드 SQL·API 변경 없음)
- ✅ PR #286 열림: verify all 통과, reviewer 반드시 0·권장 0, CI 초록, Codex ✅ fe698e3 (지적 없음)
- 머지 대기: 사람이 GitHub에서 PR #286 머지 (상대 PR이 먼저 머지되면 `git merge origin/develop` → push → CI 재확인)

## 바로 다음 할 일

1. PR #286 머지 → `/clear` → `/pickup` (머지 후 #285가 닫혔는지 확인)
2. 12/01~12/03 빈 기간 이어서: #272 `symbolRange`(U-1a) JS 정규식 리터럴·TS 객체 반환 타입의 `{` 오판 → `feature/issue-272-*`, 그다음 #267 reka-ui import 타임아웃
3. 12/03 A→B K-3c 플래그 목록 받으면 SF-1(12/04~05, Sonnet/medium)
4. 확인할 일: js-ssafy(Windows)에서 `node data/demo/team-repo/build.mjs --out <빈 폴더>` HEAD가 `360a76b`인지

## 막힌 점 / 결정 필요
- `origin/feature/issue-241-fe-deps-check`(11/27)는 NOW·작업로그 커밋만 있고 구현 없음. #241(하네스) 이어 갈지 정리할지 사람이 정한다

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. DS-09에 eval 저장소 코드를 쓰지 않는다 (AC14)
- 공개 GitHub 데모 저장소 생성·push는 사람이 한다 (`data/demo/README.md` 2절). #283(A)이 풀리면 AC6 JWT 필터 선별을 다시 확인
