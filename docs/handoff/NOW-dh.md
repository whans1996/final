# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-04 09:17 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-3e-seed-recheck

## 현재 기능

**K-3e 시드 재검토·재판정 (#333·#332, 이슈 작업·spec 없음)** · 브랜치 `feature/K-3e-seed-recheck` · 로드맵 12/04~12/05 · 판정 GMS(A 키 12/09 18:00 만료 전)

## 진행
- ✅ #226 실제 GMS 점검 완료·이슈 닫음 (FAILED·재생성 실패 복귀·재기동 복구·READY, 약 350크레딧, L-1a spec 체크리스트에 기록)
- ✅ 첫 커밋: 로드맵 K-3e 추가, HP-6 → HP-6b(12/05~06 기록·표시 #314·#140·#181·#229)·HP-6a(12/07~08 검증·환경 #131·#278·#302·#241·#228), WBS·간트, 결정로그 12-04
- ⬜ #333: `scripts/lib/seed/format.mjs` `FREQUENCY_CLAIM`(지금 `AI[^.\n]{0,40}(흔하|…)`)을 같은 줄 120자 + 백틱 안 마침표 무시로 넓힘 → seed-check node:test 먼저(red) → 걸리는 19장 문장 수정 (cs/tcp-udp, java/exception-custom·java-time·optional, javascript/destructuring-spread·web-storage, mybatis/mybatis-test, react/use-context·use-effect, security/xss, spring/rest-client, tooling/package-json, typescript/object-types-interface·ts-generics·type-assertion, vue/lifecycle-hooks·navigation-guards·slots, web/bean-validation) → 시드 SQL 재생성
- ⬜ #332: 9장(java/generics, spring/flyway, typescript/unknown-never, tooling/package-lock, vue/computed-watch, cs/dns, security/jwt, spring/transactional-event-listener, web/filter-interceptor) DS-01 안 더 맞는 reference 찾기
- ⬜ `seedSource -Pjudge=none -Pcards=…` → 사용자 승인 → prompt-evaluator GMS `-Pcards` 판정 → 플래그 수정 → 2회차 → 산출물 08·09 → /pr-review (`Roadmap: K-3e`, `Closes #333 #332`)

## 바로 다음 할 일
1. `scripts/test/` seed-check 테스트에 #333 사례(백틱 안 마침표, 40자 넘는 문장) 추가해 red → `format.mjs` `FREQUENCY_CLAIM` 고쳐 green
2. 19장 문장을 "~에서 보게 돼요"처럼 빈도 없이 수정 (카테고리별 서브에이전트 가능) → `node scripts/seed-build.mjs` → `node scripts/verify.mjs seed`

## 막힌 점 / 결정 필요
- 없음

## 주의
- 진행 순서(12-04 사용자 승인): G 갈래(Gradle·GMS) K-3e → #341 → HP-6a / N 갈래(worktree, Node만) HP-6b. Gradle 동시 실행 금지(#131)
- GMS 호출은 사용자 승인 뒤 prompt-evaluator로만. 바뀐 카드만 `-Pcards` (K-3d Gemini 110장 전체 재판정 방지)
- 12/06 주간 /progress, 12/07 교육장 #228 실측, 12/08 중간 점검, 12/09 W-1·O-1·V-3·AM-1 시작
