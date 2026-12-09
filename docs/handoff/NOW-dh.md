# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-09 13:42 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-11-qa-search

## 현재 기능
WP-11 Q&A·검색 (spec `docs/specs/WP-11-qa-search.md`, **APPROVED 12-09**) · 브랜치 `feature/WP-11-qa-search` · PR① U6·U16·K3(AC1~AC17, 12/10) → PR② K2(AC18~AC32, 12/10~12/11)

## 진행 상태
- [x] spec 승인 커밋 + 일정 반영(로드맵 WP-11 12/10~12/11, WBS·간트, 기획서 7.8절 41, 결정로그, #366 제목)
- [ ] PR① AC1~AC17 (사용자 지시: 머지 전까지 진행)
- [ ] PR② AC18~AC32

## 바로 다음 할 일
1. PR① AC1~AC3 실패 테스트 `backend/src/test/java/com/vibenote/analysis/AnalysisListSearchTest.java` → `AnalysisController.list`에 keyword·status, `AnalysisMapper.xml` `findByUser`·`countByUser` 조건
2. 이어서 AC6~AC10 `ProjectDeleteMergeTest`, AC12~AC17 검색·내보내기·바뀐 부분 base/diff, FE

## 막힌 점
없음

## 주의
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다 (git add는 파일을 골라서)
- PR #437(B) 리뷰 요청이 나에게 와 있음
- PR①은 공통 FE `utils/searchTargets.js`·`commandItems.js`(B)를 고친다 → @JoonseobKim 멘션
