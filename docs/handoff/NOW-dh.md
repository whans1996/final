# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-30 13:45 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-3c-seed-batch1

## 현재 기능

**K-3c 시드 1차: 판정 보완 + 145장 수준별 절 + 플래그 목록** · spec `docs/specs/K-3c-seed-batch1.md` APPROVED (11-30) · 브랜치 `feature/K-3c-seed-batch1` · 로드맵 K-3c 12/01~12/03 (넘겨주기 A→B 12/03 → SF-1)

## 진행

- ✅ 코드 AC1~AC4·AC8 경고·AC9·AC12 · AC5 reference 15장 교체 · AC6 DS-01 9곳 · AC7·AC8 145장 6칸 (d1d6ac8)
- ✅ AC10 시범 5장 (GMS gpt-4.1-mini, seed-source-v2): spring/ioc-container-bean·vue/provide-inject·javascript/optional-chaining-nullish·typescript/utility-types·cs/dns. 257 크레딧(카드당 51.4, K-3b 16~19의 약 3배 = 수준별 6칸), 잔여 26,475. 플래그 3장(ioc 근거 없음 48%, utility-types 48%, dns 어긋남 1+73%)
- 남은 131장 예상 6,733 → 20% 여유 **약 8,100**. 2회차까지 합치면 spec 예상 9,000을 넘을 수 있음 (사용자 확인 대기)

## 바로 다음 할 일

1. 사용자 승인 시 1회차 나머지 131장: `prompt-evaluator`로 `cd backend && LLM_PROVIDER=gms ./gradlew seedSource --console=plain` (-Pforce 없이, 시범 5장은 그대로 둠) → `node scripts/seed-check.mjs` → source-check.json 커밋
2. AC11 수정 후보: cs/dns reference 교체(RFC 1034 HTML이 갱신 목록·쪽 머리글로 쪼개져 단락 22/29가 30자 미만, 다른 RFC 5장은 정상) · dns "자원 레코드로 해석한다" 문장 어긋남 · spring/ioc-container-bean은 싱글톤·스테레오타입이 basics.html에 없음(문장 줄이거나 reference 바꿈) · 이전 후보: transactional-event-listener, java/text-block-var, switch-expression-instanceof, web/filter-interceptor, tooling/package-lock, javascript/destructuring-spread·equality-truthy
3. 크레딧 예상이 바뀌면 spec 9절·로드맵 K-3c 행 "약 9,000" 고치기

## 막힌 점 / 결정 필요
- 131장 실행 승인과 예상 크레딧(1회차 약 8,100 + 2회차) 확인

## 주의
- 공통 파일 `SeedConceptsTest`·`R__seed_concepts.sql`·datasets.json·산출물 09 → PR에 적고 @JoonseobKim 멘션
- 서브에이전트 지침 `.harness/k3c/guide.md`는 dh-home에만 있음 (AC11 수정에도 같은 기준)
