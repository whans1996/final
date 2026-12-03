# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-03 09:35 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-3d-seed-batch2

## 현재 기능

**K-3d 시드 2차 (200장 + MySQL 저장본 대조 + Gemini 판정 이번만)** · 브랜치 `feature/K-3d-seed-batch2` · spec `docs/specs/K-3d-seed-batch2.md` **APPROVED** (12-03) · 로드맵 K-3d 12/03~12/04 · Opus/high

## 진행
- ✅ spec 승인 `da17174`
- ✅ AC3(seed-check ① 빈도 주장 경고)·AC5(403 저장본 `SavedPages`, `open.via`)·AC6(`-Pjudge=gemini`, `-Pcards`, gemini 전체 실행 가드) red → green. BE seedsource 113/114 (PageFetcherTest AC2만 전체 동시 실행 때 500ms 초과, 단독 2회 통과 → #278에 사례 남길 것), node seed 67/67
- 🟡 후보 55장: dev 저장소 3개 scratchpad에 받음(빈도 집계), DS-01 새 호스트 라이선스 확인 — Lombok MIT·JUnit EPL-2.0·ESLint MIT·GitHub Docs CC BY 4.0 확인, Playwright 문서 라이선스 확인 못 함 → 쓰지 않음

## 바로 다음 할 일
1. 부록 A 후보 55장 표 작성 (cs·database·javascript·react·tooling·typescript 각 +3 이상, 37장 빈도+NCS 빈칸) → DS-01 등록(datasets.json·09)
2. 카테고리별 서브에이전트로 원고 (`.harness/k3c/guide.md` 재사용 + SF-1 부록 C (3) 지침), 빈도 주장 4장 고침(mybatis-test·dynamic-sql·type-assertion·bean-validation)
3. SF-1 ✕ 4장·△ 3절·paging reference (AC9) → seed-build → SeedConceptsTest 200장

## 막힌 점 / 결정 필요
- 없음

## 주의
- 사람 작업 대기 예정: database 12장 MySQL 저장본 (원고 뒤 URL 목록 출력)
- Gemini 실행은 사람 요청 후 prompt-evaluator, 보정 5장 → 시범 → 승인
- bash heredoc·node -e 안의 백틱·`$`·`\n`은 깨진다 → Edit 도구나 'EOF' heredoc 스크립트 파일로 쓴다 (12-03에도 두 번 깨짐)
