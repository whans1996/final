# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-09 14:55 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-11-qa-search

## 현재 기능
WP-11 Q&A·검색 (spec `docs/specs/WP-11-qa-search.md`, APPROVED 12-09) · 브랜치 `feature/WP-11-qa-search` · PR① U6·U16·K3 진행 중 (사용자 지시: 머지 전까지 진행)

## 진행 상태
- [x] spec 승인·일정 반영 (로드맵 WP-11 12/10~12/11)
- [x] PR① BE: AC1~AC3 목록 검색(bbd07dd) · AC6~AC10 프로젝트 삭제·합치기 `ProjectManageService`(6f89990) · AC12~AC17 코드 검색 `analysis/search`·내보내기·바뀐 부분 `?base=`·`/changes/diff`(328af59, java-diff-utils 4.15)
- [ ] PR① FE: AC4 `AnalysisListView` 주소 상태 · AC5 `utils/searchTargets.js` "내 분석"(auth) · AC11 프로젝트 상세 삭제·합치기 · AC14 `CodeSearchBox` · AC15 내보내기 버튼 · AC17 바뀐 부분 탭 버전 고르기·`FileDiffView`
- [ ] PR① 마무리: contract-checker·ui-verifier·reviewer·산출물(01·06)·PR
- [ ] PR② K2 AC18~AC32

## 바로 다음 할 일
1. FE `frontend/src/api/analyses.js` `fetchAnalyses({page,size,keyword,status})` → `views/AnalysisListView.vue` `useRoute` 쿼리 동기화, Vitest `views/__tests__/AnalysisListView.spec.js` AC4
2. 이어서 AC5·AC11·AC14·AC15·AC17 FE

## 막힌 점
없음

## 주의
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다
- PR① 공통 파일: BE `SecurityConfig`(공개 GET `/search`)·`ErrorCode`, FE `utils/searchTargets.js`·`commandItems.js`(B) → PR 본문 @JoonseobKim 멘션
- Python으로 파일을 쓰면 CRLF가 된다 → Node로 고친다
- spec 수정 필요: Level 값은 BEGINNER·JUNIOR·SENIOR (spec 예시의 INTERMEDIATE 고치기), 테스트 위치는 `analysis/` 패키지(ProjectDeleteMergeTest 등)
- PR #437(B) 리뷰 요청이 나에게 와 있음
