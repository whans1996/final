# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-22 17:19 · 작업자: JoonseobKim · PC: js-ssafy · 브랜치: feature/design-proof-mockup

## 현재 기능

**전체 화면 교정쇄 시안 PR** (`design-exploration/`, 앱 코드 변경 없음) · UX-15 랜딩 최종 시안은 머지 완료(PR #614) · **지금은 시안만, 앱 구현은 하지 않는다** (12-22 사용자)

## 진행
- ✅ `docs/specs/landing-mockup-final.html` (구성 + 색 W + 캐릭터 없음 + 오른쪽 직선 길). 시안 1~3은 과정 기록
- 모던 통일안은 원복. **레트로 통일안** `docs/specs/landing-mockup-retro.html` (색 2번 A 차분한 크림) 검토 중 (구현 때 `.big` nowrap·`word-break: keep-all`, 여러 폭에서 줄바꿈 확인)
- 🔎 12-22 **전체 화면 시안** `docs/specs/app-mockup-retro.html` (69화면, 원본) → **교정쇄 + 실 꿰기** `design-exploration/app-proof.html` (이 브랜치에 커밋)

## 구현할 때 반드시 (12-22 사용자: 지우라고 한 것 말고는 원래 이펙트·움직임·애니메이션 전부 그대로)
- 히어로 장면 전환·진행 막대·vn-scene-*, 이름 왜↔Why·발자국, 정거장 hop·bob, 도구 카드 애니메이션, 터널 벽, 마무리 입자 canvas
- 투어 자동 재생·hl-sweep, 투어 스크롤 펴짐(`LandingView.vue` `unfold()`·`unfoldStyle`·`data-unfold`)은 샘플 화면으로 함께 옮긴다
- 길(`LandingWayPath.vue`): 캐릭터·말풍선 제거(12-22 사용자), 직선, 스크롤 진행 칠하기·현재 정거장 강조 유지, 1099px 이하 숨김. 동작 줄이기·`?motion=off` 유지

## 바로 다음 할 일
0. 🎨 **집 PC에서 이어 하기**: `git fetch` 뒤 `git switch feature/design-proof-mockup`(머지됐으면 develop) → `design-exploration/app-proof.html`(갤러리 `index.html` 5번). 고칠 때는 `design-exploration/build/`의 CSS·JS를 고치고 `node design-exploration/build/build.cjs`. 사용자 확인 뒤 수정 또는 앱 적용 범위 결정
- js-ssafy에만 남은 것(커밋 안 함): `FR-1-ui-mockup-1.html` 점검 반영, 결정로그 7줄(UX-14 2·랜딩 5), `landing-mockup-1~3.html`
1. `docs/specs/app-mockup-retro.html`은 참고 자료로만 씀. 구현은 사용자가 말할 때만(그때 origin/develop 새 브랜치, `landing-mockup-final.html` 머리 주석 기준, 로드맵 UX-15·16·WBS·간트·작업로그 기록)
2. 구현 때 `scripts/lib/demo/scenes.mjs` 장면 1(A 영역)이 `/`의 투어를 기다리므로 같이 고치고 @whans1996 멘션
3. REL-1(발표 자료·제출 zip)은 A 작업이 끝난 뒤

## 막힌 점 / 결정 필요
- 투어를 옮기면 발표 시연 장면 1이 깨짐(12/24 발표): 장면을 샘플 화면으로 바꿀지
- 색을 바꾸면 앱 전체(팀원 화면 포함)가 바뀜 / 옛 시안 파일 삭제 여부
- 구현 때 `/samples`의 서버 샘플 목록·빈 상태의 `/#sample` 링크(`SampleListView.vue`)는 구현 때 유지·수정
