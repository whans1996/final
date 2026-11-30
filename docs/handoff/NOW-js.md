# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 15:01 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/U-1d-landing-gsap

## 현재 기능

**U-1d 랜딩 스크롤 연출 GSAP** · 브랜치 `feature/U-1d-landing-gsap` · spec `docs/specs/U-1d-landing-gsap.md` **DONE (PR #282)** · PR #282 머지 대기

## 진행

- ✅ AC1~AC10 구현·검증, reviewer 반영, Codex 1회차 P1·P2 반영 (f526c43)
- ✅ **Codex ✅ f526c43** (재리뷰 2회) · CI 초록 (Frontend·하네스·PR 제목·Codex, BE는 변경 없어 skip)
- ✅ 완료 표시: spec DONE, 로드맵 U-1d 11/30, **DS-09 12/01~12/06으로 당김**(12/04~05는 SF-1이라 쉼, 사용자 선택, 결정로그) · 04 WBS·05 간트·기획서 7.4b 같이 고침

## 바로 다음 할 일

1. 사람이 GitHub에서 PR #282 머지 (상대 PR이 먼저 머지됐으면 `git merge origin/develop` → push → CI 초록 다시 확인)
2. `/clear` → `/pickup` → DS-09 데모 데이터 `/spec DS-09` (12/01~12/06, 팀 프로젝트 시나리오 소형 저장소. 기획서 4.7·결정로그 DS-09 행 참고, `data/datasets.json` split 확인)
3. 12/03 A→B K-3c 플래그 목록 받으면 SF-1 (12/04~12/05)

## 막힌 점 / 결정 필요
- 없음
## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- A 파일(`QuizQuestion.vue`·`CodeViewer.vue`·`sample.json`)은 고치지 않는다
- 미머지 원격 브랜치 `feature/issue-241-fe-deps-check`(harness, NOW 문서 커밋 1개) 남아 있음
