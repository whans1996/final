# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-30 13:32 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-3c-seed-batch1

## 현재 기능

**K-3c 시드 1차: 판정 보완 + 145장 수준별 절 + 플래그 목록** · spec `docs/specs/K-3c-seed-batch1.md` APPROVED (11-30) · 브랜치 `feature/K-3c-seed-batch1` (push d1d6ac8, pre-push 통과) · 로드맵 K-3c 12/01~12/03 (넘겨주기 A→B 12/03 → SF-1)

## 진행

- ✅ 코드 AC1~AC4·AC8 경고·AC9·AC12 · AC6 DS-01 9곳 · AC5 reference 15장 교체
- ✅ AC7·AC8 (d1d6ac8): 145장, 6칸 모두. 후보 표 spec 부록 A. `seed-check` ①② 오류 0, `--be` 오류 0, BE 테스트·하네스 seed 54 통과. `SeedConceptsTest` K3c_AC7·K3c_AC8
- ✅ `-Pjudge=none` 새 60장: 51장 chars ≥ 3000. database 9장은 dev.mysql.com HTTP 403 → **열림 실패 플래그로 넘김** (사용자 선택 11-30, 결정로그·spec 9절, 후속 #280 K-3d). AC10 판정 대상 136장

## 바로 다음 할 일

1. `/clear` → 새 세션 (Opus/high). 사용자가 요청하면 AC10 1회차: `prompt-evaluator`로 카테고리 섞은 시범 5장 (예: `cd backend && LLM_PROVIDER=gms ./gradlew seedSource -Pcard=react/use-effect` 등 5번) → 예상 크레딧(20% 여유) 보고 → 승인 시 136장 전체 (`-Pforce` 없이, v1 85장은 낡음이라 자동 재판정)
2. AC11 수정 후보(1회차 뒤): reference가 주제 일부만 다룸 — spring/transactional-event-listener, java/text-block-var(var 없음), java/switch-expression-instanceof(instanceof 없음), web/filter-interceptor(단락 2개), tooling/package-lock(npm ci 없음), javascript/destructuring-spread(전개 없음)·equality-truthy(truthy 없음)
3. 그 뒤 2회차 → `seed-check` 플래그 목록·이해도 표본 → 산출물 09·08 → `/pr-review`

## 막힌 점 / 결정 필요
- GMS 판정은 사람 요청으로만 (약 9,000 이하 예상, 잔여 27,302 11-29 기준)

## 주의
- 공통 파일 `SeedConceptsTest`·`R__seed_concepts.sql`·datasets.json·산출물 09 → PR에 적고 @JoonseobKim 멘션
- 서브에이전트 지침 `.harness/k3c/guide.md`는 dh-home에만 있음 (AC11 수정에도 같은 기준)
