# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-30 12:59 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-3c-seed-batch1

## 현재 기능

**K-3c 시드 1차: 판정 보완 + 145장 수준별 절 + 플래그 목록** · spec `docs/specs/K-3c-seed-batch1.md` APPROVED (11-30) · 브랜치 `feature/K-3c-seed-batch1` · 로드맵 K-3c 12/01~12/03 (넘겨주기 A→B 12/03 → SF-1)

## 진행

- ✅ 코드 AC1~AC4·AC8 경고·AC9·AC12 · AC6 DS-01 9곳 · AC5 reference 15장 교체 (커밋 785d930까지)
- ✅ AC7 후보 표 = spec **부록 A** (60장) · 원고 145장 6칸 완료 (서브에이전트 14개, **미커밋**). `seed-build` 145장, `seed-check` ①② 오류 0, `--be` 오류 0 (② 경고 437은 모두 기존 85장 맥락 경고, 새 60장 0)
- ✅ `-Pjudge=none` 새 60장: 51장 chars ≥ 3000. **dev.mysql.com 9장(database/*)은 러너에서 HTTP 403** (curl UA만 200, 정직한 UA는 403. UA 위장은 하지 않음)
- 🔨 `SeedConceptsTest` K3c_AC7(145장·카테고리별)·K3c_AC8(6칸) 추가, K1_AC1 NULL 단언 제거 · datasets.json DS-05·산출물 09 145장 반영 (미커밋). `verify.mjs be` 실행 중

## 바로 다음 할 일

1. `node scripts/verify.mjs be` 통과 확인 (실패 시 시드 이름 LIKE 검색 테스트 의심, 예: "제네릭"·"TypeScript 제네릭") → 커밋 `feat(K-3c): AC7·AC8 시드 145장과 수준별 6칸` → push
2. 사용자 결정: database 9장 reference (MySQL 403) — 열림 실패로 B에 넘길지 / 다른 출처로 바꿀지
3. AC11 수정 후보 메모: spring/transactional-event-listener·java/text-block-var·java/switch-expression-instanceof·web/filter-interceptor·tooling/package-lock reference가 주제 일부만 다룸
4. 사용자 요청 시 AC10 시범 5장 판정 (`prompt-evaluator`, 카테고리 섞기)

## 막힌 점 / 결정 필요
- database 9장 MySQL 403 (위 2). 위험: 12/02 저녁에 원고가 늦으면 알림 (원고는 이미 끝남)

## 주의
- `SeedConceptsTest`·`R__seed_concepts.sql`·datasets.json·산출물 09는 공통 → PR에 적고 @JoonseobKim 멘션
