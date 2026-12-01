# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-01 09:20 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/SF-1-seed-review-batch1

## 현재 기능

**SF-1 시드 1차 플래그 확인·이해도 표본** · spec `docs/specs/SF-1-seed-review-batch1.md` APPROVED · 브랜치 `feature/SF-1-seed-review-batch1` · 로드맵 12/02~12/03 (넘겨주기 12/03 B→A → K-3d, K-3d가 고친 카드 재판정 확인됨) · PR 아직 없음

## 진행

- ✅ AC1 대상 76장 (`a542dff`): 플래그 51(①18장·27문장/②19/③4/④10) + 표본만 25, 근거 없음 431문장
- ✅ develop #297 병합 + spec 날짜 12/03 맞춤 (`2fbed68`)
- ✅ AC2 작업표 `.harness/sf1/` 76장, AI 칸 전부 채움 (커밋 안 함). 순서표·"먼저 볼 것" 8곳: `.harness/sf1/README.md`
  - ① 27문장 전부 근거 찾음 → 판정기 오판 후보
  - ③④ 14장: 틀린 듯 3(transaction-propagation·rest-http-methods·mybatis/paging), 사소 2
  - ② 431문장: 근거 찾음 259·일부 8·사실 주장 아님 95·못 찾음 67·틀린 듯 2
  - 표본 39장: ○19 △19 ✕1(web/filter-interceptor)
  - 도구 `tools/build.mjs`(생성)·`fill.mjs`(ai-*.json 채움)·`where.mjs`

## 바로 다음 할 일

1. 사람(B): `.harness/sf1/README.md` "먼저 볼 것" → 순서표 1~18(①)의 근거 위치를 열어 spec 부록 A-1에 27행 (AC3), 이어 A-3 14행(AC5)·A-2(AC4)·B(AC6)
2. 고칠 카드는 `data/seed/concepts/<category>/<slug>.md` 수정 → `node scripts/seed-build.mjs` → `seed-build --check`·`node scripts/seed-check.mjs --be` 오류 0·`./gradlew test --tests "*SeedConceptsTest"` (AC7), 낡음 수 = 부록 C 고친 카드 수 (AC8)
3. 부록 C·09 DS-05 단락·작업로그 AI 활용(판정기 오판 27/27) 뒤 `/pr-review` (@whans1996)

## 막힌 점 / 결정 필요
- 없음 (AC3~AC6은 사람 판단 차례)

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 작업표를 다시 만들면 `build.mjs` 뒤 반드시 `fill.mjs` (build가 AI 칸을 비움)
