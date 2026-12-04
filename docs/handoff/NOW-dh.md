# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-04 10:27 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-3e-seed-recheck

## 현재 기능

**K-3e 시드 재검토·재판정 (#333·#332 + SF-2 낡음 39장, 이슈 작업·spec 없음)** · 브랜치 `feature/K-3e-seed-recheck` · 로드맵 12/04~12/05 · 판정: GMS 시범 5장 → 나머지 53장·2회차 Gemini (12-04 사용자 선택)

## 진행
- ✅ #226 GMS 점검·이슈 닫음 · ✅ 문서 `c83aea1`·`75bf6ae` · ✅ #333 `a892e80`·`7258b93` (빈도 경고 0) · ✅ #332 9장 reference 유지(결정로그 12-04)
- ✅ GMS 시범 5장 `f0050fe` (410크레딧) · ✅ Gemini 1회차 53장 `e4918e6`: 통과 26 · 근거 없음 플래그 4 · 판정 실패 23 (**Gemini 402 18장**: tooling/eslint부터 이름순 끝까지 = 결제·한도 소진 추정, 응답 형식 5장)
- ✅ 플래그 7장(근거 없음 6·어긋남 1) 검토: SF-2 A-2에서 B가 문장별로 이미 확인한 카드라 다시 쓰지 않음(판정 단락 밖·reference 한계). 실제 문제 2문장만 고침: database/subquery "보통 `SELECT 1`"(MySQL 문서: EXISTS 안 SELECT 목록 무시) · cs/uri-url userinfo 폐기 문장(RFC 3986 3.2.1 = `user:password` 형식만 폐기)
- 🟡 2회차 대기: 사용자가 Gemini 결제 확인 뒤 사람이 직접 실행 (12-04 사용자 선택 1번). 목록 25장 = 판정 실패 23 + 고친 2, `.harness/k3e-gemini-round2.txt`

## 바로 다음 할 일
1. (사람) Google AI Studio 결제·지출 한도 확인 → `cd backend && ./gradlew seedSource -Pjudge=gemini -Pcards=$(cat ../.harness/k3e-gemini-round2.txt)` (판정 실패 카드는 `-Pforce` 없이 다시 판정됨)
2. `node scripts/seed-check.mjs` → 2회차 결과 확인, 판정 실패가 남으면 한 번 더 실행. 새 플래그는 AC8처럼 오판 추정/실제 오류 구분, 실제 오류만 고침
3. 산출물 08(실측표: GMS 시범 단가·Gemini 토큰)·09(DS-05 판정 모델, #332 한계 cs/dns·filter-interceptor) → /pr-review (`Roadmap: K-3e`, `Closes #333`, `Closes #332`, @JoonseobKim 알림: SF-2 고친 카드 재판정 결과·고친 2문장)

## 막힌 점 / 결정 필요
- ⛔ Gemini 402 (결제) → 사람이 해결해야 2회차 가능. 12/05까지 못 풀면 K-3e 일정 재조정 필요

## 주의
- 진행 순서(12-04 승인): G 갈래 K-3e → #341 → HP-6a / N 갈래(worktree) HP-6b. Gradle 동시 실행 금지(#131)
- 남은 플래그 OLD 10장(gpt-4.1-mini, K-3c·SF-1 오판 확인)은 K-3e 범위 밖
- 12/06 /progress, 12/07 교육장 #228, 12/08 중간 점검, 12/09 W-1·O-1·V-3·AM-1
