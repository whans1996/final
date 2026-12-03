# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-03 20:10 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/SF-2-seed-review-batch2

## 현재 기능

**SF-2 시드 2차 플래그 확인·이해도 표본** · 브랜치 `feature/SF-2-seed-review-batch2` · spec `docs/specs/SF-2-seed-review-batch2.md` APPROVED · **AC1~AC12 모두 끝** (12-03) · `/pr-review` 진행 중 (PR 아직 없음) · 로드맵 SF-2 12/10~12/11 → 실제 12/03
## 진행
- ✅ 확인 대상 72장: SF-1 이어 씀(① 18문장·② gpt 4장·표본 19장) + 작업표 41장 B 판정. SF-1 ✕ 4장 모두 풀림
- ✅ 카드 39장 수정 = seed-check 낡음 39 (AC10). seed-check --be 오류 0, SeedConceptsTest 10/10
- ✅ /pr-review: verifier all 통과(12-03). AC5 남은 6장(process-thread·authorize-http-requests·database 4장)을 B가 직접 열어 근거 확인 → A-2 근거 확인 16·미확인 183, C-3·09에서 "AC5 미충족" 뺌 (4867205)
- ⏳ reviewer 에이전트 결과 대기 → 분류·반영
## 바로 다음 할 일
1. reviewer 지적 분류(반드시 수정/권장/무시) → 반드시 수정은 `fix(SF-2): …` 커밋
2. `.harness/pr-SF-2.md` 작성 (템플릿 `.github/pull_request_template.md`, `Roadmap: SF-2`, @whans1996 멘션: 상대 영역 `data/seed/concepts/` 39장·`docs/로드맵.md`, 공통 `R__seed_concepts.sql`) → `node scripts/roadmap.mjs --check-body .harness/pr-SF-2.md` → 사용자 확인 → push(timeout 600000) → `gh pr create --base develop`
3. Codex 루프(`node scripts/codex-review.mjs <PR> --request --wait --status` 백그라운드) → COMPLETE 뒤 완료 표시 커밋: spec DONE, `docs/로드맵.md` 73행·`docs/산출물/04-WBS.md` 192행·`05-간트차트.md` 168행 SF-2를 12/03~12/03으로
## 막힌 점 / 결정 필요
- 없음
## 주의
- `seedSource -Pjudge=none`을 MySQL 저장본 없이 돌리면 `data/seed/source-check.json` database 14장이 403으로 덮어써진다 → `git checkout data/seed/source-check.json`
- `.harness/sf2/` 작업표는 이 PC(js-home)에만 있다 (커밋 안 함)
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출 금지. Gradle 한 번에 하나. stash pop 금지
