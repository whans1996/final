# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-09 15:52 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-11-qa-search

## 현재 기능
WP-11 Q&A·검색 (spec `docs/specs/WP-11-qa-search.md`, APPROVED 12-09) · 브랜치 `feature/WP-11-qa-search` · PR① U6·U16·K3 마무리 중 (사용자 지시: 머지 전까지 진행)

## 진행 상태
- [x] spec 승인·일정 반영 (로드맵 WP-11 12/10~12/11)
- [x] PR① BE AC1~AC3·AC6~AC10·AC12~AC17 (bbd07dd·6f89990·328af59)
- [x] PR① FE AC4·AC5 (029520e) · AC11 `ProjectMergeDialog` (0214890) · AC14 `CodeSearchBox`·AC15 `AnalysisExportButton`·AC17 `FileDiffView`·버전 고르기 (a576a26)
- [ ] PR① 마무리: contract-checker·reviewer·ui-verifier(BE local + FE dev)·산출물(01 요구사항·06 화면 설계서 스크린샷·08 java-diff-utils 라이선스)·PR
- [ ] PR② K2 AC18~AC32 (V58 `code_questions`·`code_chunk_embeddings`)

## 바로 다음 할 일
1. contract-checker·reviewer 결과 반영 (지적 모두 검증)
2. BE `bootRun local` + FE `npm run dev` → ui-verifier: `/analyses?keyword=`, `/projects/:id` 삭제·합치기 확인창, `/analyses/:id?tab=files` 코드 검색, `?tab=changes&base=` 줄 차이 (데스크톱·모바일)
3. 산출물 01·06·08 → `/pr-review` (PR 본문 `Roadmap: WP-11 (일부)`, `Refs #366`, @JoonseobKim: SecurityConfig·ErrorCode·searchTargets·commandItems·HeaderSearch·AppHeader·AppShell)

## 막힌 점
없음

## 주의
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다
- 공통 파일 변경: BE `SecurityConfig`·`ErrorCode`, FE `utils/searchTargets.js`·`commandItems.js`·`components/shell/HeaderSearch.vue`·`AppHeader.vue`(member prop)·`layouts/AppShell.vue` → PR 본문 @JoonseobKim
- 내보내기 수준 이름은 앱 표기(입문·주니어·숙련)로 맞춤
- PR #437(B) 리뷰 요청이 나에게 와 있음
