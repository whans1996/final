# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-13 20:28 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/UC-4-code-map

## 현재 기능
UC 묶음 PR 단계 (사용자 지시 "가능한 이슈 전부 머지 전까지"). UC-1 PR #495·UC-6 PR #496 모두 Codex COMPLETE·머지 대기. 지금 **UC-4 코드 지도** (`feature/UC-4-code-map`, spec `docs/specs/UC-4-code-map.md` APPROVED, #487). 다음 UC-7 → UC-5 → UC-9.

## 진행 상태
- [x] UC-4 M1~M11 구현 + AC1~AC12 테스트 (structureZoom `linksOf`·`startTrail`·폴더 `layoutLayer`, StructureGraph 선·미니맵 12개·패널 links, 탭 범례 접기·생성 코드 묶음 `utils/unresolvedGroups.js`·펼칠 때 렌더, `?tab=map`), 06 화면설계서·결정로그(M5 4분의 3 기준)·CODEOWNERS
- [ ] `verify.mjs fe` → 커밋 → ui-verifier(데스크톱·375px) → PR(Roadmap: UC-4, Closes #487) → Codex

## 바로 다음 할 일
1. UC-4 커밋·push·PR·Codex. 완료 표시 커밋: spec DONE, 로드맵 UC-4 12/13, WBS `PR #… 🟡`, 간트
2. UC-7: `feature/UC-6-card-data`에서 `feature/UC-7-new-cards`, spec `docs/specs/UC-7-new-cards.md`, scratchpad `uc7/new/**` 카드 20장 복사 → `node scripts/seed-build.mjs` → `verify.mjs seed`·SeedConceptsTest
3. UC-5(#488 분석 화면 UX), UC-9(#492 공통 UI, @JoonseobKim)

## 막힌 점
- 없음

## 주의
- 브랜치를 오갈 때 수정 파일이 어느 브랜치 것인지 확인. push 검증 중에는 작업 트리를 바꾸지 않는다
- 메모리: BE 검증·push는 `GRADLE_OPTS=-Dorg.gradle.workers.max=2`
