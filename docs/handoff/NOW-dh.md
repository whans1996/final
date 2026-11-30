# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-30 15:55 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-3c-seed-batch1

## 현재 기능

**K-3c 시드 1차: 판정 보완 + 145장 수준별 절 + 플래그 목록** · spec `docs/specs/K-3c-seed-batch1.md` APPROVED (11-30) · 브랜치 `feature/K-3c-seed-batch1` · 로드맵 K-3c 12/01~12/03 (넘겨주기 A→B 12/03 → SF-1)

## 진행
- ✅ 코드 AC1~AC4·AC8 경고·AC9·AC12 · AC5 · AC6 · AC7·AC8 145장 6칸 (d1d6ac8)
- ✅ AC10 1회차 136장: 9,507 크레딧, 플래그 84 = 열림 실패 9 + 판정 실패 29 + 판정 플래그 46 (796a6d3c)
- 🔨 나눠 판정 `seed-source-v3` (이번 세션): `SourceJudge.judge()`가 30문장(`CHUNK`)씩 조각 판정 → 카드 번호로 되돌려 합침, 조각 실패 = 카드 실패(`조각 i/n: ` 이유), 뒤 조각 안 부름. `chunkCount()`로 `SourceCheckJob` 예상 호출 = 조각 수 합. `judge.md`에 "passages에는 [번호](1~n)만, 카드 문장 번호가 아니다". JS `PROMPT_VERSION` v3. 테스트 `SourceJudgeTest#AC10_*`, `SourceCheckJobTest#AC10_*` (red 확인·green 검증 중)
- ✅ AC11 수정 목록: `.harness/k3c/fix/<cat>__<slug>.md` 41장 971문장 (판정 플래그 46장 중 오판 추정 어긋남만 있는 5장 제외: es-modules·jsx-component·use-context·scheduled·type-assertion)

## 바로 다음 할 일
1. green이면 커밋 `feat(K-3c): AC10 2회차 30문장씩 나눠 판정 (seed-source-v3)` + push
2. reference 교체 4장 후보 (DS-01 호스트): cs/dns → MDN en-US `Learn_web_development/Howto/Web_mechanics/What_is_a_domain_name`, javascript/equality-truthy → MDN en-US `Guide/Expressions_and_operators`(비교·논리 연산자·falsy), web/async-await-promise → MDN en-US `Guide/Using_promises`, web/response-entity → `spring-framework/reference/web/webmvc/mvc-controller/ann-methods/responseentity.html`. 카드 reference 바꾼 뒤 `./gradlew seedSource -Pjudge=none -Pcard=<key>`로 페이지 받고 passages 확인
3. AC11 서브에이전트(카테고리별, `.harness/k3c/guide.md` + fix 목록): 근거 없는 사실 문장을 페이지 단락 사실로 고치거나 지움, `seed-check.mjs --card` 오류 0 → `seed-check --be`
4. 사람 승인 뒤 `prompt-evaluator`로 v3 136장 판정(2회차, 약 11,400) → 커밋 → 산출물 09·08 → `/pr-review`

## 막힌 점 / 결정 필요
- 2회차 v3 판정 실행 승인 (약 11,400 크레딧)

## 주의
- 공통 파일 `SeedConceptsTest`·`R__seed_concepts.sql`·datasets.json·산출물 09 → PR에 적고 @JoonseobKim 멘션. GMS 키는 팀 공용 → PR에 사용량 적기
- `.harness/k3c/guide.md`·`fix/`는 dh-home에만 있음. v3로 올려 seed-check가 136장을 "판정 낡음" 경고(2회차 전까지 정상)
