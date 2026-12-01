# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-01 09:16 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/SF-1-seed-review-batch1

## 현재 기능

**SF-1 시드 1차 플래그 확인·이해도 표본** · spec `docs/specs/SF-1-seed-review-batch1.md` APPROVED · 브랜치 `feature/SF-1-seed-review-batch1` · 로드맵 **12/02~12/03** (develop #297 A 결정, 넘겨주기 12/03 B→A → K-3d. K-3d가 고친 카드 재판정 확인됨) · PR 아직 없음

## 진행

- ✅ AC1 대상 76장 (`a542dff`): 플래그 51(①18장·27문장/②19/③4/④10) + 표본만 25, 근거 없음 431문장, K-3c와 차이 없음
- ✅ develop #297 병합(`280e76e`, 충돌 4곳 develop 쪽) + spec 날짜 12/03 맞춤(`2fbed68`)
- 🔨 AC2 작업표 `.harness/sf1/`(76장, 순서표 `README.md`, 커밋 안 함). 도구 `tools/build.mjs`(생성)·`fill.mjs`(ai-*.json 채움)·`where.mjs`(절 찾기)
  - ✅ ① 27문장(`ai-1-contra.json`): 전부 근거 찾음 → 오판 후보
  - ✅ ③④ 14장(`ai-2-direct.json`): 틀린 듯 3(transaction-propagation 예외 삼킴, rest-http-methods POST 캐시 이유, mybatis/paging databaseId), 사소 고침 2, paging reference를 MyBatis sqlmap-xml로 바꾸자는 제안
  - ✅ 표본 39장(`ai-4-sample-s1/s2.json`): ○19 △19 ✕1(web/filter-interceptor). es-modules 예제 import 경로 오류 의심
  - 🔨 ② 431문장: cs-2 58 완료, 남은 373(security-1·security-2·spring·web·cs-1) 서브에이전트 실행 중 → `ai-3-nf-<묶음>.json`

## 바로 다음 할 일

1. 남은 `ai-3-nf-*.json` 5개가 생기면 `node .harness/sf1/tools/fill.mjs` → `grep -c 'AI 제안: ⬜' .harness/sf1/*.md` 합계 0 확인 → spec 체크리스트 "작업표" 체크(AC2 완료)
2. 사람(B): `.harness/sf1/README.md` 순서대로 근거 위치를 열어 부록 A-1(27행)·A-3(14행)·A-2·B에 기록 (AC3~AC6), 고칠 카드는 Markdown 수정 후 `node scripts/seed-build.mjs`
3. 작업표를 다시 만들면 `build.mjs` 뒤 반드시 `fill.mjs`
4. PR 때 @whans1996 멘션: K-3 기간 A 영역 예외, 넘겨주기 12/03

## 막힌 점 / 결정 필요
- 없음 (AC3~AC6은 사람 판단 차례)

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 작업표·`tools/pages*/`(문서 원문 캐시)는 `.harness`라 커밋되지 않는다
