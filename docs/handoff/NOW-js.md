# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-01 10:54 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/SF-1-seed-review-batch1

## 현재 기능

**SF-1 시드 1차 플래그 확인·이해도 표본** · spec `docs/specs/SF-1-seed-review-batch1.md` APPROVED · 브랜치 `feature/SF-1-seed-review-batch1` (push 안 함) · 로드맵 12/02~12/03 (넘겨주기 12/03 B→A → K-3d) · PR 아직 없음

## 진행

- ✅ AC1·AC2 (작업표 `.harness/sf1/` 커밋 안 함) · ✅ AC3 ① 27문장 A-1: 오판 확인 25 · 고침 2
- ✅ AC5 ③④ 14장 A-3: 이상 없음 10 · 고침 4
- ✅ AC4 ② 431문장 A-2: 근거 확인 28·고침 17·지움 1·사실 주장 아님 141·미확인 244
- ✅ AC6 표본 39장 부록 B (`ac62b1a`): ○20·△15 고침·✕4(filter-interceptor·dns·n-plus-one·composables → K-3d), 이해됨 51% (고친 뒤 90%)
- ✅ AC7·AC8: 카드 36장 수정, 145장·이름 그대로, seed-build --check·seed-check 오류 0, 커밋 hook 관련 테스트 통과. 낡음 32 = 36 − ④ 3 − 예제만 1
- ✅ AC9 부록 C (재판정 대상 36장 표, 넘기는 것, 작성 지침 8유형) · AC10 09 DS-05 단락·변경 이력, 작업로그 AI 활용 · 기획서 4절 SF 예외 구절 · spec 체크리스트
- 결정: paging reference 안 바꿈(결정로그 236, 부록 C 제안), 다시 써야 하는 절은 K-3d로

## 바로 다음 할 일

1. 새 세션(`/clear`) → `/pr-review`: reviewer·verifier(be: `SeedConceptsTest`), PR 본문 `Roadmap: SF-1`, "K-3d에 넘기는 것"(부록 C 요약: 고친 36장, ✕4, paging reference 제안, 미확인 244, 작성 지침) + @whans1996, "공통 코드 변경"에 `data/seed/`·`R__seed_concepts.sql`(결정로그 239·246 예외), eval 라벨 내용 금지
2. `/pr-review` 10단계: spec 상태 DONE, 로드맵·WBS(04)·간트(05) SF-1 끝 날짜(머지일)

## 막힌 점 / 결정 필요 — 없음

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 작업표를 다시 만들면 `build.mjs` 뒤 반드시 `fill.mjs` (build가 AI 칸을 비움)
