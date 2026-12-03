# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-03 15:09 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/SF-2-seed-review-batch2

## 현재 기능

**SF-2 시드 2차 플래그 확인·이해도 표본** · 브랜치 `feature/SF-2-seed-review-batch2` · spec `docs/specs/SF-2-seed-review-batch2.md` APPROVED · 로드맵 SF-2 12/10~12/11 (12/03 일찍 시작, 끝나면 로드맵 실제 날짜로)
## 진행
- ✅ AC1·AC2 부록 A 머리 (3a12f28): 200장·플래그 28, 표본 44 + java·react·cs +6 = 50, 확인 대상 72장
- ✅ SF-1 이어 쓰기 (986fe7f, 사용자 선택): A-1 ① 18문장 오판 확인 · A-2 gpt 4장(tls-https·tcp-udp·security-test·response-entity) · 부록 B 표본 19장. spring/testcontainers 예제 불일치는 남음(B 확인)
- 🔨 AC3 작업표: Sonnet 에이전트 8개가 `.harness/sf2/<category>__<slug>.md` 41장 작성 중 (지침 `.harness/sf2/_instructions.md`, 커밋 안 함)
## 바로 다음 할 일
1. 작업표 41장이 다 생겼는지 `ls .harness/sf2/` 확인 (빠진 카드는 지침 파일로 다시 작성), 에이전트 요약으로 `.harness/sf2/README.md` 순서표(먼저 볼 것: 틀린 듯·✕·예제 오류) 만들기
2. B 확인 순서: SF-1 ✕ 4장(cs/dns·web/filter-interceptor·mybatis/n-plus-one·vue/composables) 판정 → ③ 3장(react/lifting-state-up·cs/utf8-unicode·java/switch-expression-instanceof) 직접 읽기 → ② 11장 183문장 → 표본 31장 → C-1 지침 재발
3. B 판정을 spec 부록 A-2·A-3·B·C-1에 채우고 카드 수정 → `node scripts/seed-build.mjs` → `seed-build --check`·`seed-check --be`·`SeedConceptsTest` (AC9), 낡음 수 대조 (AC10)
## 막힌 점 / 결정 필요
- 없음
## 주의
- `seedSource -Pjudge=none`을 MySQL 저장본 없이 돌리면 `data/seed/source-check.json` database 14장이 403으로 덮어써진다 → `git checkout data/seed/source-check.json` (커밋 금지)
- 986fe7f는 아직 push 안 함 (작업표 정리 뒤 함께)
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. eval 분할 데이터 열지 않음
- 과금 가능한 LLM 호출 금지. Gradle은 한 번에 하나씩(#278). stash pop 금지 (예전 stash `sf1-spec` 보존 중)
- PR 본문 @whans1996 멘션(시드 원본 A 영역), `Roadmap: SF-2`
