# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-03 15:03 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/SF-2-seed-review-batch2

## 현재 기능

**SF-2 시드 2차 플래그 확인·이해도 표본** · 브랜치 `feature/SF-2-seed-review-batch2` (push함) · spec `docs/specs/SF-2-seed-review-batch2.md` APPROVED · 로드맵 SF-2 12/10~12/11 (12/03 일찍 시작, 끝나면 로드맵 실제 날짜로)
## 진행
- ✅ develop(K-3d #334 머지본) 합침 (NOW-js 충돌은 develop 쪽)
- ✅ AC1·AC2: 부록 A 머리에 대상 장수. 200장·플래그 28(① 11장 18문장 · ② 14장 · ③ 3장 · ④ 0), 표본 44 + AC2로 java·react·cs +6 = 50, 확인 대상 72장. K-3d 부록 C와 차이 없음
- SF-1 이어 쓸 후보: ① 18문장(SF-1 A-1과 같은 절) · ② gpt 3장 · 표본 14장 (본문 변경 없음). 새로 볼 것: ② 11장 183문장 + tls-https 17, ③ 3장, 표본 36장
- ⬜ AC3 작업표 `.harness/sf2/` (진행 방식 사용자 확인 중: 서브에이전트 / 직접)
## 바로 다음 할 일
1. 작업표 만들기 (AC3): 대상 = 부록 A 머리 "새로 볼 것". 근거 발췌는 `.harness/seed-check/report.md` ③ 플래그 목록, database 4장·cs/tcp-udp는 발췌 없음 (MySQL은 브라우저로)
2. B 확인 순서: SF-1 ✕ 4장(dns·filter-interceptor·n-plus-one·composables) 판정 → ① (SF-1 이어 씀) → ③ 3장 직접 읽기 → ② → 표본 → C-1 지침 재발
## 막힌 점 / 결정 필요
- 없음
## 주의
- `seedSource -Pjudge=none`을 MySQL 저장본 없이 돌리면 `data/seed/source-check.json` database 14장이 403으로 덮어써진다 → `git checkout data/seed/source-check.json` (커밋 금지)
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. eval 분할 데이터 열지 않음
- 과금 가능한 LLM 호출 금지. Gradle은 한 번에 하나씩(#278). stash pop 금지 (예전 stash `sf1-spec` 보존 중)
- PR 본문 @whans1996 멘션(시드 원본 A 영역), `Roadmap: SF-2`
