# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 13:42 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-26b-ts-react-structure

## 현재 기능

**F-26b ① TS·React 구조** · spec `docs/specs/F-26b-ts-react-structure.md` APPROVED · 브랜치 `feature/F-26b-ts-react-structure` · 로드맵 12/02~12/08 · `/pr-review` 진행 중 (AC 14개 green, PR 생성 직전)

## 진행
- ✅ AC1~AC14 구현·테스트, contract-checker 불일치 0, ui-verifier 통과, DS-09 AC7 수동(분석 27, `JwtAuthenticationFilter.java` 선별), #121 본문 정리, 산출물 06·08·09
- ✅ reviewer 반드시 수정 1 + 권장 9 모두 반영 (04c4800·142001f·5eab700·b3d7622·66727e6·527367b, 사용자 선택). 결정로그 12-01 행 추가
- 🟡 pre-push 전체 검증 + push 진행 중 (백그라운드)

## 바로 다음 할 일
1. push 성공 확인 → `node scripts/pr-screens.mjs SC-07`로 `SC-07-overview-unselected-api-*` 링크를 만들어 `.harness/pr-F-26b.md`의 `SCREENS_PLACEHOLDER`를 바꾼다
2. `gh pr create --base develop --title "feat(F-26b): TS·React 구조와 선별 보강, 개요 API 전체 탐지" --body-file .harness/pr-F-26b.md`
3. `gh pr checks <번호>`, `node scripts/codex-review.mjs <번호> --request --wait --status` (백그라운드)로 Codex 루프
4. CI 초록 + Codex COMPLETE 뒤 완료 표시 커밋(spec DONE, 로드맵·WBS·간트 F-26b 행 실제 날짜)

## 막힌 점 / 결정 필요
- 없음

## 주의
- PR 본문: 공통 파일 `backend/build.gradle`·`ci.yml`·`CLAUDE.md`·`data/demo/README.md` → @JoonseobKim 멘션 (초안에 있음), `Closes #283`·`Closes #156`
- `verify.mjs all`은 harness를 포함하지 않는다(원래부터). 하네스는 `verify.mjs harness`로 따로
