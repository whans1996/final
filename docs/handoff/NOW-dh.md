# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-30 15:23 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-3c-seed-batch1

## 현재 기능

**K-3c 시드 1차: 판정 보완 + 145장 수준별 절 + 플래그 목록** · spec `docs/specs/K-3c-seed-batch1.md` APPROVED (11-30) · 브랜치 `feature/K-3c-seed-batch1` · 로드맵 K-3c 12/01~12/03 (넘겨주기 A→B 12/03 → SF-1)

## 진행

- ✅ 코드 AC1~AC4·AC8 경고·AC9·AC12 · AC5 · AC6 · AC7·AC8 145장 6칸 (d1d6ac8)
- ✅ AC10 1회차 136장: 9,507 크레딧(예상 8,100 +14%, 호출 173 = 재시도 42), 잔여 17,225. 플래그 84 = 열림 실패 9 + 판정 실패 29 + 판정 플래그 46. 문장 근거 있음 3702·어긋남 13(약 11개 오판)·근거 없음 1547·ADVICE 577
- ✅ 방향 결정 (사용자 선택, spec 9절·결정로그 11-30·로드맵 K-3c 행): 2회차는 30문장씩 나눠 판정(`seed-source-v3`), A안 = AC11 수정 먼저 → v3 136장 한 번(약 11,400)

## 바로 다음 할 일

1. `/clear` → 새 세션 Opus/high. 나눠 판정 TDD: `backend/src/test/java/com/vibenote/seedsource/SourceJudge.java` `judge()`가 문장을 최대 30개 조각으로 나눠 조각마다 호출(문장 번호 조각 안 1부터, 단락은 카드 단위 같은 목록·번호 그대로), 응답을 카드 번호로 되돌려 합침(calls·토큰 합산), 조각 하나 실패 = 카드 실패(재시도 조각당 1회). `PROMPT_VERSION` → `seed-source-v3`. `judge.md`에 "passages에는 단락 [번호](1~n)만, 문장 번호 아님" 줄. 테스트 `SourceJudgeTest#K3c_AC10_*`(31문장 → 2회 호출·번호 되돌림·조각 실패면 카드 실패)
2. AC11 한 번 수정 (서브에이전트, `.harness/k3c/guide.md` 기준): reference 교체 4장 javascript/equality-truthy·cs/dns·web/async-await-promise·web/response-entity + 판정 플래그 46장의 근거 없는 사실 문장 정리 (목록 `.harness/seed-check/report.md`). 오판 추정 어긋남(array-methods·es-modules·type-assertion·scheduled·springdoc·jsx-component·use-context)은 고치지 않고 PR에 적음. 진짜 후보 cs/dns "자원 레코드로 해석한다"
3. 사람 승인 뒤 `prompt-evaluator`로 v3 136장 판정(2회차) → 커밋 → 산출물 09·08 → `/pr-review`

## 막힌 점 / 결정 필요
- 2회차 v3 판정 실행 승인 (약 11,400 크레딧)

## 주의
- 공통 파일 `SeedConceptsTest`·`R__seed_concepts.sql`·datasets.json·산출물 09 → PR에 적고 @JoonseobKim 멘션. GMS 키는 팀 공용 → PR에 사용량 적기
- 서브에이전트 지침 `.harness/k3c/guide.md`는 dh-home에만 있음
