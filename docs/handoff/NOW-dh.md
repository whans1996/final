# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-13 21:18 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/UC-4-code-map

## 현재 기능
UC 묶음 PR 단계 (사용자 지시 "가능한 이슈 전부 머지 전까지"). UC-1 #495·UC-6 #496 Codex COMPLETE·머지 대기. **UC-4 #497** Codex P2 2건 반영 중. UC-7은 `feature/UC-7-new-cards`(UC-6 위)에 wip 커밋(카드 20장·생성본·SeedConceptsTest 240·09 데이터셋, `verify seed` 통과).

## 진행 상태
- [x] UC-4 Codex P2: 같은 줄 사이 노드를 뚫는 가로선 → `StructureGraph.vue` `between()`이면 아래 U자, FQN `io.spring.graphql.types.Article` 생성 코드 판정(`unresolvedGroups.js`)
- [ ] UC-4 push → `node scripts/codex-review.mjs 497 --request --wait --status`
- [ ] UC-7: BE 테스트(SeedConceptsTest·NcsUnitSeedTest·ConceptPrerequisiteTest) → 커밋(feat) → PR(Roadmap: UC-7, Closes #490, base develop, UC-6 머지 전이면 본문에 "UC-6 위" 명시) → Codex → 완료 표시

## 바로 다음 할 일
1. UC-4 Codex COMPLETE 확인
2. `git switch feature/UC-7-new-cards` → `GRADLE_OPTS=-Dorg.gradle.workers.max=2 ./gradlew test --tests "*SeedConceptsTest" --tests "*NcsUnitSeedTest" --tests "*ConceptPrerequisite*"` → wip를 feat 커밋으로
3. UC-5(#488 D1~D10·N1~N3·P1·P2·U15~U17) spec → 구현, 그다음 UC-9(#492, @JoonseobKim)

## 막힌 점
- 없음

## 주의
- 브랜치를 오갈 때 수정 파일이 어느 브랜치 것인지 확인. push 검증 중에는 작업 트리를 바꾸지 않는다
- 메모리: BE 검증·push는 `GRADLE_OPTS=-Dorg.gradle.workers.max=2`
