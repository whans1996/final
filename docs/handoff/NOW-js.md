# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 16:22 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/DS-09-demo-data

## 현재 기능

**DS-09 데모 데이터** · spec `docs/specs/DS-09-demo-data.md` DONE (PR #284) · 브랜치 `feature/DS-09-demo-data` · 로드맵 11/30 완료 (12/01~12/06에서 당김)

## 진행

- ✅ PR #284 열림: CI 9개 초록, Codex ✅ 6f069f7 (P2 1건 → #285 `DemoDataTest` 종료 챌린지 검증 시계 고정, area:B)
- ✅ reviewer 반드시 수정 0, 권장 7건 반영 (`build.test.mjs` 13개, `DemoDataTest` 9개)
- ✅ 완료 표시 커밋: spec DONE, 로드맵·04 WBS·05 간트 DS-09 행 11/30
- 머지 대기: 사람이 GitHub에서 PR #284 머지 (상대 PR이 먼저 머지되면 `git merge origin/develop` → push → CI 재확인)

## 바로 다음 할 일

1. PR #284 머지 → `/clear` → `/pickup`
2. B 남은 항목은 모두 A 넘겨주기 대기: SF-1 12/04~05(K-3c 12/03), SF-2(K-3d 12/10), EV-2(E-2·F-27b). 12/01~12/03은 비어 있다 → 내 영역 이슈(#285 Clock 고정, #267 reka-ui 타임아웃, #272 symbolRange 중괄호)나 B 여유 작업(C-4 → J3-11·12, 로드맵에 행 추가)을 고른다
3. 확인할 일: js-ssafy(Windows)에서 `node data/demo/team-repo/build.mjs --out <빈 폴더>` HEAD가 `360a76b`인지

## 막힌 점 / 결정 필요
- 없음

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. DS-09에 eval 저장소 코드를 쓰지 않는다 (AC14)
- 공개 GitHub 데모 저장소 생성·push는 사람이 한다 (`data/demo/README.md` 2절). #283(A)이 풀리면 AC6 JWT 필터 선별을 다시 확인
