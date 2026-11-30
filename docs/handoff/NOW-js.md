# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 15:14 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/DS-09-demo-data

## 현재 기능

**DS-09 데모 데이터** (시연용 소형 팀 저장소 + 데모 회원·활동) · spec `docs/specs/DS-09-demo-data.md` **APPROVED (11-30)** · 브랜치 `feature/DS-09-demo-data` · 로드맵 12/01~12/06 (12/04~05는 SF-1)

## 진행

- ✅ U-1d PR #282 머지 (11/30 15:04, 로드맵 날짜와 같아 재조정 없음)
- ✅ DS-09 spec 초안 AC1~AC15 (저장소 빌더 AC1~6, demo 프로필 시드 AC7~14, 문서 AC15)
- ✅ 결정 4개 (사용자 선택, 결정로그 11-30 행): 공개 GitHub 별도 저장소 + 시연 때 v2 push / `demo` 프로필 Flyway `db/demo/R__seed_demo_data.sql` / 공개 비밀번호·모두 USER / 팀·멤버까지 시드

## 바로 다음 할 일

1. (완료) spec 승인 커밋·push
2. `/clear` → `/implement DS-09` (Opus/high): 먼저 `data/demo/team-repo/build.mjs` + `build.test.mjs`(AC1~5), 다음 `application-demo.yml`·`db/demo/R__seed_demo_data.sql`·`DemoDataTest`(별도 데이터베이스, AC7~14)
3. 12/03 A→B K-3c 플래그 목록 받으면 SF-1 (12/04~12/05)

## 막힌 점 / 결정 필요
- 없음
## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. DS-09에 eval 저장소 코드를 쓰지 않는다 (AC14)
- 저장소 빌더는 `scripts/`(하네스, A) 말고 `data/demo/`에 둔다. `application-demo.yml`·`db/demo`는 공통이라 구현 PR에서 A @멘션
- 공개 GitHub 저장소 생성·push는 사람이 한다
- 미머지 원격 브랜치 `feature/issue-241-fe-deps-check`(harness, NOW 문서 커밋 1개) 남아 있음
