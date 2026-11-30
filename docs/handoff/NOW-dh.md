# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-30 09:35 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/SD-1-landing-sample

## 현재 기능

**SD-1 랜딩용 샘플 분석 데이터 (B LP-1용)** · spec `docs/specs/SD-1-landing-sample.md` APPROVED (11-30) · 브랜치 `feature/SD-1-landing-sample` · 로드맵 SD-1 12/01 (B 넘겨주기 12/01)

## 진행

- ✅ AC1 러너 `structure` · ✅ AC2~AC8 `scripts/landing-sample.mjs` + `mergeReports` · ✅ AC9 NOTICE
- ✅ GMS 1차 17회 + JUNIOR 재실행 6회 (gpt-4.1-mini) → ✅ AC7 `frontend/src/views/landing/sample.json` 고정 (532e15c)
- ✅ 산출물 06·08·09, 결정로그 11-30 2행, develop 합침 (PR #276)
- ⬜ `/pr-review`

## 바로 다음 할 일

1. `/clear` → `/pr-review` (Opus/high): reviewer·verifier → PR 본문에 `Roadmap: SD-1`, @JoonseobKim 멘션(spec 3절 모양 확인, `StructureService` 정적 `analyze()`·`related.mjs` 공통 변경), 다듬은 내역은 `.harness/landing/curate-edits.md`(이 PC에만 있음)를 붙인다
2. 머지 뒤 K-3c (12/02~12/04, 12/04 B 넘겨주기)

## 막힌 점 / 결정 필요
- B 확인: spec 3절 모양이 LP-1에 충분한지 (PR에서)

## 주의
- 개념 3개(스프링 부트 자동 구성·Mapper↔XML·#{}와 ${})는 App·XML에만 걸리고 CityMapper.java에는 형광펜이 없다
- 다시 만들 때: `fetch` → 러너(fixture 경로는 루트 기준) → `build --report … [--report …]` → 다듬기 → prettier → `check`
- DS-02-04에는 컨트롤러 없음 → 흐름 NO_API
