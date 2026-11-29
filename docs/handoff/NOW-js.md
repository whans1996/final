# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 20:28 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/U-1a-flow-replay

## 현재 기능

**U-1a 실행 흐름 재생 (Shiki + 형광펜 이동)** · spec `docs/specs/U-1a-flow-replay.md` APPROVED 11-29 · 브랜치 `feature/U-1a-flow-replay` · `/implement U-1a` 진행 중
이번 세션 목표: AC1~AC4 → AC5·AC6 (ShikiCode) → AC7~AC12 (FlowReplay)

## 진행

- ✅ AC1~AC4 `src/utils/symbolRange.js` `findSymbolRange` + `src/utils/__tests__/symbolRange.spec.js` 31개 통과 (주석·문자열을 공백으로 지운 뒤 정규식·괄호 짝. .vue는 <script>만, XML은 `<!-- -->` 지움)
- ✅ AC5·AC6 `shiki@4.6.0`, `utils/shikiLang.js`, `composables/useShiki.js`(공통 폴더 → PR @멘션), `components/replay/ShikiCode.vue` (+spec 28개). 실제 tokenize로 vue·java 색 확인
- ✅ AC7~AC12 `components/replay/FlowReplay.vue`(+`FlowReplay.spec.js` 19개), `composables/useReducedMotion.js`(+spec). ←→ 키는 코드 상자 안에서는 가로 스크롤이라 무시
- ✅ AC7·AC14 진입: `AnalysisFlowCard.vue`(A) "흐름 재생" 버튼·`FlowReplay`, `AnalysisFlowsTab.vue`(A) `:analysis-id` 한 줄, 카드 spec 5개 추가. verify fe ✅, 빌드에서 Shiki는 core·engine·테마·언어 별도 청크(진입 청크 0)
- ✅ 산출물 06 SC-07 실행 흐름 탭에 흐름 재생 단락 (4eb9814)
- ✅ /pr-review: verifier all ✅, reviewer 반드시 1(다크 토큰 색 9addda0)·권장 4(Java 호출 오탐·O(n²) 상한 4a12fd5, 포커스·라벨·useShiki 테스트 b5edcce) 반영, spec 9절에 해석 기록
- 🔨 AC13 ui-verifier 실행 중 (BE local·FE dev 떠 있음, 테스트 계정·DONE 흐름은 에이전트가 만듦)
- 이름 하나만 온 symbol은 타입 선언 줄 → 없으면 같은 이름 함수, `a.b.Type`처럼 끝이 타입이면 그 줄 (spec AC2 해석)

## 바로 다음 할 일

1. ui-verifier 결과(AC13) 반영 → 스크린샷을 `docs/산출물/screens/SC-07-flow-replay-{desktop,mobile}.png`로 복사, `06-화면설계서.md` SC-07 표에 img 행, 커밋·push 후 `node scripts/pr-screens.mjs SC-07`
2. `.harness/pr-U-1a.md` 작성(`Roadmap: U-1a`, 공통 코드 변경 @whans1996: AnalysisFlowCard·AnalysisFlowsTab·카드 spec·useShiki·useReducedMotion·package.json·CODEOWNERS) → `node scripts/roadmap.mjs --check-body` → 사용자 확인 후 `gh pr create --base develop` → Codex 루프

## 막힌 점 / 결정 필요
- 없음

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다.** symbolRange 테스트 조각은 직접 쓴 것
- A 파일(`AnalysisFlowCard.vue`·`AnalysisFlowsTab.vue`)을 고치면 PR에 @whans1996 멘션
- `feature/issue-241-fe-deps-check`는 하네스(김동환 담당)라 손대지 않음
