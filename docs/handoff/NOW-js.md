# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 17:20 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-272-symbolrange-brace

## 현재 기능

**#272 symbolRange 중괄호 오판** (U-1a 후속, area:B) · spec 없음(이슈) · 브랜치 `feature/issue-272-symbolrange-brace` · **PR #287 열림** (Closes #272, Roadmap 줄 없음)

## 진행

- ✅ 정규식 리터럴 지우기(`maskCode(src, jsRegex)`·`regexEnd`), TS 반환 타입 건너뛰기(`bodyFrom(..., arrow)`·`skipReturnType`) `71e8259`
- ✅ reviewer 반드시 1(O(n²))·권장 3 반영 `be526bc` (`noRegexBefore`·`typeScan.failedBefore`, 상한 200/2000자·깊이 8, 여러 줄 반환 타입)
- ✅ Codex 1회차 P2 2건 반영 `98187cc`: 문자열 리터럴 반환 타입(`typeScan.src` 원문 따옴표), `.in`·`.delete` 속성 뒤 나눗셈(`afterDot`). 57 통과, push됨
- ⏳ Codex 재리뷰 2회차 대기 (head 98187cc)

## 바로 다음 할 일

1. `node scripts/codex-review.mjs 287` 확인 → FINDINGS면 `symbolRange.spec.js` 마지막 describe(`#272`)에 실패 테스트 먼저 → `symbolRange.js` 수정 → push → `--request --wait --status` 재요청. COMPLETE면 NOW에 `Codex ✅ <sha>` → 사람이 GitHub에서 머지
2. 그다음 #267 reka-ui import 타임아웃 (`frontend/vitest.config.js` 이미 사전 번들, 이슈 본문에서 남은 일 확인)
3. 12/03 A→B K-3c 플래그 목록 받으면 SF-1(12/04~05, Sonnet/medium)
4. 확인할 일: js-ssafy(Windows)에서 `node data/demo/team-repo/build.mjs --out <빈 폴더>` HEAD가 `360a76b`인지

## 막힌 점 / 결정 필요
- `origin/feature/issue-241-fe-deps-check`(11/27)는 NOW·작업로그 커밋만 있고 구현 없음. #241(하네스) 이어 갈지 정리할지 사람이 정한다

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- AC4 성능 테스트는 병렬 실행에서 느려진다 (상수만 낮춘 판은 hook에서 1.3초로 실패했음). 측정은 scratchpad `prof.mjs` 대신 `node -e`로 `findSymbolRange`를 직접 재면 된다
- 같은 주제로 Codex 재리뷰 2회 뒤에도 지적이 나오면 멈추고 사람에게 묻는다 (`/pr-review` 8-3)
