# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 21:41 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-274-u1b-ui-verify

## 현재 기능

**#274 U-1b ui-verifier 화면 확인·SC-07 구조 탭 스크린샷** (U-1b PR #273 머지됨, spec `docs/specs/U-1b-structure-graph-flow.md` DONE) · 브랜치 `feature/issue-274-u1b-ui-verify` (develop 기준) · 인증 재생성 대기

## 진행

- ✅ U-1b PR #273 머지 (head 56e0ae4, CI 초록·Codex ✅)
- ✅ develop에 빠진 완료 표시 커밋 a9c57fc를 이 브랜치에 cherry-pick (7a46c2b: spec DONE, 로드맵·WBS·간트 U-1b 11/29, 06 스크린샷 줄 #274)
- ⬜ ui-verifier: 11-29 21:35 실행 → `.harness/auth.json` 만료로 로그인 화면 리다이렉트, 점검 0개

## 바로 다음 할 일

1. 사람이 로그인 상태 새로 만들기: `! cd frontend && npx playwright codegen --save-storage=../.harness/auth.json http://localhost:5173/login` → 로그인 후 창 닫기 (BE `bootRun --args='--spring.profiles.active=local'`·FE `npm run dev` 실행 중이어야 함)
2. ui-verifier: DONE이고 간선 있는 분석 `/analyses/{id}?tab=structure`, 데스크톱 1280·375 × 라이트·다크. 노드 선택·레이어 칩 끄기(전체 보기로 안 튀는지)·끌기·휠은 페이지 스크롤·Ctrl/⌘ + 휠 확대·Tab 이동·375 가로 스크롤 없음·미니맵 없음
3. 문제 있으면 이 브랜치에서 실패 테스트부터 (`components/graph/__tests__/StructureGraph.spec.js`) 고침 → `fix(U-1b): …`
4. 스크린샷 → `docs/산출물/screens/SC-07-structure-{desktop,mobile}.png`, 06 SC-07 "스크린샷" 줄을 `<img>`로 → push → PR (`Closes #274`, `Roadmap` 줄 없음) → `node scripts/pr-screens.mjs SC-07` → Codex 루프
5. 원격에 다시 생긴 `feature/U-1b-structure-graph-flow`(a9c57fc, 머지 뒤 실수로 push) 삭제: `git push origin --delete feature/U-1b-structure-graph-flow`

## 막힌 점 / 결정 필요
- ui-verifier 인증 만료: auth.json에 refresh_token 쿠키 하나만 있고 1회용이라 이미 소비됨. 사람이 1번을 해야 진행 가능

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 이 브랜치 upstream이 `origin/develop`으로 잡혀 있다 → push는 `git push -u origin feature/issue-274-u1b-ui-verify`로 명시
- B 일정 11/30~12/02 비어 있음(LP-1 12/03은 A SD-1 넘겨받은 뒤). #274 뒤 #267·#272 또는 `/spec LP-1`
- 김동환 L-1c `/pr-review` 예정: 공통 파일(V19 마이그레이션·`UserStatsMapper.xml`·`UserStatsResponse`)로 나를 멘션할 것
- `feature/issue-241-fe-deps-check`는 하네스(김동환 담당)라 손대지 않음
