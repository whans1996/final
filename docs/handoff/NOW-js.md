# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 17:40 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-272-symbolrange-brace

## 현재 기능

**#272 symbolRange 중괄호 오판** (U-1a 후속, area:B) · spec 없음(이슈) · 브랜치 `feature/issue-272-symbolrange-brace` · **PR #287 열림** (Closes #272, Roadmap 줄 없음)

## 진행

- ✅ 정규식 리터럴 지우기·TS 반환 타입 건너뛰기 `71e8259`, reviewer 반영(O(n), 여러 줄 반환 타입) `be526bc`
- ✅ Codex 1회차 P2 2건 `98187cc` (문자열 리터럴 반환 타입 `typeScan.src`, `.in` 속성 뒤 나눗셈 `afterDot`)
- ✅ Codex 2회차 P2 1건 `2728e59`: `REGEX_AFTER_WORDS`에서 `of`·`await` 제외. 58 통과, push됨
- ⏳ Codex 3회차 대기 (head 2728e59). 사용자 결정(11/30): 나눗셈·정규식 판정 주제로 **또 지적이 나오면 고치지 않고** follow-up 이슈로 이관 → `--resolve`

## 바로 다음 할 일

1. `node scripts/codex-review.mjs 287` 확인 → COMPLETE면 NOW에 `Codex ✅ <sha>` → 사람이 GitHub에서 머지. 나눗셈·정규식 주제 FINDINGS면 `gh issue create --label follow-up --label area:B --assignee @me` → 스레드에 `#<이슈> 로 이관` 답글 → `--resolve`. 다른 주제면 실패 테스트부터 (`symbolRange.spec.js` 마지막 describe)
2. 그다음 #267 reka-ui import 타임아웃 (`frontend/vitest.config.js` 이미 사전 번들, 이슈 본문에서 남은 일 확인)
3. 12/03 A→B K-3c 플래그 목록 받으면 SF-1(12/04~05, Sonnet/medium)
4. 확인할 일: js-ssafy(Windows)에서 `node data/demo/team-repo/build.mjs --out <빈 폴더>` HEAD가 `360a76b`인지

## 막힌 점 / 결정 필요
- `origin/feature/issue-241-fe-deps-check`(11/27)는 NOW·작업로그 커밋만 있고 구현 없음. #241(하네스) 이어 갈지 정리할지 사람이 정한다

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- pre-push 전체 FE 테스트에서 `QuizView.spec.js` "AC6 만점이 아니어도 … 색종이" (A 영역)가 부하 때 1회 실패, 단독 3회·재push 통과 (flaky)
- AC4 성능 테스트는 병렬 실행에서 느려진다 (상수만 낮춘 판은 hook에서 1.3초로 실패했음)
