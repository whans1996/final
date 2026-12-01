# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-01 09:05 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/SF-1-seed-review-batch1

## 현재 기능

**SF-1 시드 1차 플래그 확인·이해도 표본** · spec `docs/specs/SF-1-seed-review-batch1.md` APPROVED · 브랜치 `feature/SF-1-seed-review-batch1` · 로드맵 12/01~12/02 (넘겨주기 12/02 B→A → K-3d) · PR 아직 없음

## 진행

- ✅ AC1 대상 76장 확정 (`a542dff`): 플래그 51(①18장·27문장 / ②19장 / ③4 / ④10) + 표본만 25, 근거 없음 431문장, K-3c와 차이 없음. 부록 A 머리에 기록
- ✅ `seedSource -Pjudge=none` (GMS 0회, source-check.json 변경 없음) → 근거 발췌 39장
- 🔨 AC2 작업표 `.harness/sf1/` 76장 + `README.md`(확인 순서표) 생성 (커밋 안 함). 생성기 `.harness/sf1/tools/build.mjs`, AI 제안 채우기 `fill.mjs` + `ai-*.json`, 절 찾기 `where.mjs`
  - ✅ ① 27문장 AI 제안 채움 (`ai-1-contra.json`): 27개 모두 근거 찾음 → 오판 후보 (금지문 반대로 읽음·React 19 문법 등)
  - ⬜ ③④ 14장 사전 읽기 · ② 431문장 근거 위치 · 표본 39장 메모

## 바로 다음 할 일

1. 사람(B): `.harness/sf1/README.md` 순서 1~18(①)부터 근거 위치를 열어 보고 부록 A-1에 27행 기록 (AC3)
2. Claude: ③④ 14장 사전 읽기 → `ai-2-direct.json`(`_card` 키) 작성 후 `node .harness/sf1/tools/fill.mjs`
3. Claude: ② 431문장 근거 위치·제안 → `ai-3-nf-<category>.json` (작업표 "reference 페이지 후보 단락"이 141문장에 있음, 317문장은 의미로 찾아야 함)
4. 작업표를 다시 만들 때는 `build.mjs` 뒤 반드시 `fill.mjs` (build가 AI 칸을 비움)
5. PR 때 @whans1996 멘션: K-3 기간 A 영역 예외, 넘겨주기 12/02, K-3d 재판정 대상 확인 요청

## 막힌 점 / 결정 필요
- K-3d가 SF-1 고친 카드를 함께 재판정하는 것은 A 확인 필요 (spec 84행)
- ② 431문장 AI 준비 분량이 커서 진행 방식(이 세션 계속 / 새 세션 / 카테고리별 분담) 사용자 결정 대기

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 작업표·`tools/pages/`(문서 원문 캐시)는 `.harness`라 커밋되지 않는다
- `git stash list`에 `sf1-spec`이 남아 있다 (내용은 이 브랜치에 반영됨, 사람이 지워도 된다)
