# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-03 19:59 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/SF-2-seed-review-batch2

## 현재 기능

**SF-2 시드 2차 플래그 확인·이해도 표본** · 브랜치 `feature/SF-2-seed-review-batch2` · spec `docs/specs/SF-2-seed-review-batch2.md` APPROVED · **AC1~AC12 모두 끝** (12-03) · 로드맵 SF-2 12/10~12/11 → 실제 12/03 (/pr-review 10단계에서 로드맵·WBS·간트 당김)
## 진행
- ✅ 확인 대상 72장: SF-1 이어 씀(① 18문장·② gpt 4장·표본 19장) + 작업표 41장 B 판정. SF-1 ✕ 4장 모두 풀림
- ✅ 카드 39장 수정 = seed-check 낡음 39 (AC10). seed-check --be 오류 0, SeedConceptsTest 10/10, LicensesView 테스트 12/12
- ✅ 부록 A-1~A-3·B·C-1~C-3, 09 DS-05 절·변경 이력, DS-01에 Spring for GraphQL(Apache-2.0) 추가, 결정로그 12-03 행, 작업로그
## 바로 다음 할 일
1. `/pr-review SF-2` (Opus/medium 새 세션 권장): verifier(seed·fe·harness)·reviewer → PR 본문 `Roadmap: SF-2`, @whans1996 멘션(시드 원본 A 영역, `data/seed/concepts/` 39장·`R__seed_concepts.sql`), 완료 표시 커밋에서 spec DONE·로드맵·04 WBS·05 간트 SF-2를 12/03~12/03으로
2. (선택) B가 AC5 미충족 6장 근거 문장을 열면 A-2 행 "근거 확인: 없음 (… 확인 대기)"를 근거 확인 1로, C-3·09 숫자 고치기: process-thread join.html · authorize #authorizing-endpoints · subquery all-subqueries.html · group-by group-by-handling.html · join semijoins.html · index optimization-indexes.html
## 막힌 점 / 결정 필요
- 없음
## 주의
- `seedSource -Pjudge=none`을 MySQL 저장본 없이 돌리면 `data/seed/source-check.json` database 14장이 403으로 덮어써진다 → `git checkout data/seed/source-check.json`
- `.harness/sf2/` 작업표는 이 PC(js-home)에만 있다 (커밋 안 함)
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출 금지. Gradle 한 번에 하나. stash pop 금지
