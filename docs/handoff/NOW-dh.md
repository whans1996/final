# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-30 15:15 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-3c-seed-batch1

## 현재 기능

**K-3c 시드 1차: 판정 보완 + 145장 수준별 절 + 플래그 목록** · spec `docs/specs/K-3c-seed-batch1.md` APPROVED (11-30) · 브랜치 `feature/K-3c-seed-batch1` · 로드맵 K-3c 12/01~12/03 (넘겨주기 A→B 12/03 → SF-1)

## 진행

- ✅ 코드 AC1~AC4·AC8 경고·AC9·AC12 · AC5 · AC6 · AC7·AC8 145장 6칸 (d1d6ac8)
- ✅ AC10 1회차 136장 (시범 5장 257 + 본 131장 9,250 = 9,507 크레딧, 승인 예상 8,100 초과 +14%. 잔여 17,225, 12-09 만료). 호출 173(재시도 42), 입력 851k/출력 361k
- 결과: 플래그 84 = 열림 실패 9(database) + **판정 실패 29** + 판정 플래그 46. 문장 근거 있음 3702·어긋남 13·근거 없음 1547·ADVICE 577
- 판정 실패 원인: 카드 문장 50~90개(K-3b 중앙값 11, 실패 0)라 모델이 문장 번호를 `passages`에 적음(없는 단락 번호). `SourceJudge.parse` 170·176·189줄 검증이 카드 전체를 실패시킴
- 어긋남 13개 중 약 11개는 판정 이유가 문장을 지지하는 오판(array-methods·es-modules·type-assertion·scheduled·springdoc·jsx-component). use-context는 React 19 `<Ctx value>`를 구식 기준으로 반박. 진짜 후보는 cs/dns 1개

## 바로 다음 할 일

1. 사용자와 방향 결정 (판정 실패 처리 방식·AC11 범위·2회차 크레딧) → spec 9절·결정로그·로드맵 K-3c 행 "약 9,000" 고치기
2. AC11 후보: 단락 깨진 reference 교체(javascript/equality-truthy 76% 30자 미만, cs/dns, web/async-await-promise, web/response-entity), 근거 없음 위주 38장 문장 정리. 목록은 `.harness/seed-check/report.md`

## 막힌 점 / 결정 필요
- 판정 실패 29장 처리 방식과 2회차 크레딧 승인

## 주의
- 공통 파일 `SeedConceptsTest`·`R__seed_concepts.sql`·datasets.json·산출물 09 → PR에 적고 @JoonseobKim 멘션
- 서브에이전트 지침 `.harness/k3c/guide.md`는 dh-home에만 있음 (AC11 수정에도 같은 기준)
