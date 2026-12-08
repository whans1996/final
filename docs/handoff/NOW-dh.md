# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-08 13:01 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-5-map-zoom

## 현재 기능

**WP-5 코드 지도 PR② 지도 확장** · 브랜치 `feature/WP-5-map-zoom` · spec `docs/specs/WP-5-code-map.md` 2.2절 (AC15~AC22) APPROVED · 이슈 #364·#121 · 기간 12/09~12/10 (12-08 이틀 당김)

## 진행
- ✅ PR① #434 머지 (12-08, CI 9개·Codex COMPLETE). spec 체크리스트 PR① [x]
- ✅ 일정: PR② 12/09~12/10, PR③ 12/10~12/11, WP-5 끝 12/11 (로드맵·spec 1.2절 표·기획서 7.8절 40·WBS·간트·결정로그 12-08)
- ⏳ PR② 시작 전

## 바로 다음 할 일
1. `/implement WP-5` → spec 2.2절 AC15~AC22 읽고 이번 세션 목표 AC 정하기 (D1·E4 지도 확대·묶음, D4, #121 F-21a 드문 경우 6개)
2. AC마다 실패 테스트 먼저: BE `backend/src/test/java/com/vibenote/analysis/structure/` (StructureAnalyzer·StructureControllerTest), FE `components/graph/__tests__/StructureGraph.spec.js`·`components/analysis/__tests__/AnalysisStructureTab.spec.js`
3. #432(.tsx·.jsx 줄 범위) 흡수 여부를 spec "결정 필요"에 적고 사람에게 묻기
4. PR 본문 `Roadmap: WP-5 (일부)`, `Closes #121`, `Refs #364`, @JoonseobKim (components/graph·utils/structureGraph.js가 B 영역)

## 막힌 점 / 결정 필요
- B 일감 재배분(12/09~12/14 B 로드맵 항목 없음, A 12/12~14 과밀): 사용자·김준섭 합의 대기
- AC14 단계 배지 E2E는 WP-14로 넘김 (결정로그 12-08, PR #434에서 확인 요청)

## 주의
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 이 세션 것이 아님 → 커밋하지 않는다
- `npx prettier --write`에 `scripts/` 파일을 넣지 않는다 (하네스 파일 전체를 다시 씀)
- 부하가 크면 하네스 시간 테스트(`hooks-run.test.mjs` session-start 15초)·QuizView·AnalysisRequest가 한 번씩 실패 → 단독 재실행으로 확인
