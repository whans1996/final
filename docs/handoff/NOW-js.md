# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-22 10:20 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-14-mockup-2

## 현재 기능

**UX-14 FR-1 시안 2** · 브랜치 `feature/UX-14-mockup-2` · PR 없음(push 전) · Opus/medium

## 진행
- ✅ 로드맵·WBS·간트·결정로그에 UX-14 행
- ✅ 레퍼런스 1(thestoryarchive.net: 타이핑 검색창, connections 그래프)로 `docs/specs/FR-1-ui-mockup-2.html` 초안: 18장 + 검색 마인드맵·묶음·나무. 1280·375 가로 넘침 0, 콘솔 에러 0
- ✅ 정본 `FR-1-ui.md` 시안 행, 결정로그 1행
- ⏳ 사용자 피드백·다음 레퍼런스

## 바로 다음 할 일
1. 사용자 피드백을 시안 2에 반영 (데이터·화면 함수는 파일 아래 `<script>`: `FLOWS`·`EDGES`·`MIND`·`renderMap`·`renderMind`)
2. 마음에 든다고 하면 `/pr-review` (Roadmap: UX-14, A 멘션) → WBS·간트 완료 표시
3. 보기: `cd docs/specs && python3 -m http.server 8765` → http://127.0.0.1:8765/FR-1-ui-mockup-2.html (파일 더블클릭도 됨)

## 막힌 점 / 결정 필요
- 검색·마인드맵은 spec에 없는 새 기능 → 구현할지, 누가(FR-1은 A) 언제 할지 사람 결정 (12/24 발표)

## 주의
- 시안을 바꾸면 움직임도 같이(사용자 12-22). 숨은 브라우저 창에서는 애니메이션이 멈춰 흐리게 찍힘 → "동작 줄이기"로 확인
- 과금 LLM 금지. 수준 이름 입문·주니어·숙련
