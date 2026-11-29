# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 19:48 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/U-1a-flow-replay

## 현재 기능

**U-1a 실행 흐름 재생 (Shiki + 형광펜 이동)** · spec `docs/specs/U-1a-flow-replay.md` **APPROVED 11-29** · 브랜치 `feature/U-1a-flow-replay` (spec 승인 커밋 push됨)
U-1을 a 흐름 재생 / b 구조 그래프 Vue Flow / c 퀴즈·복습 보상(L-1c 뒤) / d 랜딩 GSAP(LP-1 뒤)로 나눔 (11-29 사용자 결정). 비는 11/30~12/02에 U-1a를 앞당김

## 진행

- ✅ PR #270(#267) 11/29 머지. #267은 Windows 확인 대기라 열어 둠
- ✅ U-1a spec 초안 AC1~AC14: FE `findSymbolRange`로 symbol 위치 찾기, `ShikiCode`(동적 import, 실패 시 평문), `FlowReplay`(이전·다음·칩·←→·자동 재생 4초, reduced-motion이면 자동 재생 없음)
- 새 파일은 B 소유 `src/components/replay/`, A 파일은 `AnalysisFlowCard.vue`·`AnalysisFlowsTab.vue` 최소 수정 + @whans1996 멘션

## 바로 다음 할 일

1. 로드맵·WBS·간트·기획서 7.4b·결정로그에 U-1a~d 분할 반영 완료 (spec 승인 커밋)
2. **다음: `/clear` 후 `/implement U-1a`** (Opus/high): AC1~AC4 `frontend/src/utils/__tests__/symbolRange.spec.js`부터 red → `src/utils/symbolRange.js` `findSymbolRange`. 그다음 `shiki` 설치·`useShiki`·`ShikiCode`(AC5·6) → `FlowReplay`(AC7~12) → `AnalysisFlowCard` 진입점·CODEOWNERS 줄

## 막힌 점 / 결정 필요
- 없음

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다.** symbolRange 테스트 조각은 직접 쓴다
- `feature/issue-241-fe-deps-check`는 하네스(김동환 담당)라 손대지 않음
