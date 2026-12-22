# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-22 09:44 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-13-ux-research

## 현재 기능

**UX-13 2차 + 시안 2 준비** · 브랜치 `feature/UX-13-ux-research` · PR #602 열림(2차 모양·완료 표시·시안 1 이름 바꿈, CI·Codex 대기) · #601 머지됨(12-22 09:28) · Opus/medium

## 진행
- ✅ #601: 조사 문서 `docs/specs/FR-1-ui-research.md`, 발표 전 필수 7가지, 시안 움직임 재생, 랜딩 기준 모양
- ✅ #602: 구현된 공개 화면(샘플·개념 카드·커뮤니티·공개 분석·챌린지) 값으로 시안 부품 맞춤, 정본 2절 기록, WBS ✅·간트 done
- ✅ 시안 파일 이름 `docs/specs/FR-1-ui-mockup.html` → **시안 1** `docs/specs/FR-1-ui-mockup-1.html` (정본 9행·조사 문서 링크 고침, 커밋 11f026c5)
- ⏳ 시안 2: 사용자가 "아예 다른 형태로, 18장 전부, 레퍼런스를 줄게요" → 레퍼런스 대기

## 바로 다음 할 일
1. 사용자 레퍼런스(링크·스크린샷)를 받으면 `docs/specs/FR-1-ui-mockup-2.html` 새로 만들기: 시안 1과 같은 18장·같은 화면 id(`scr-Main`…`scr-buddy`)·같은 데이터(studymate), 움직임 재생 스크립트(시안 1 맨 아래 `<script>` 블록: `stepper`·`PLAY`·`unfold`)를 가져와 새 모양에 맞춤. 정본 `FR-1-ui.md` 머리 표 "시안" 행에 시안 2 추가, 결정로그 1행
2. PR #602 CI·Codex 확인(`node scripts/codex-review.mjs 602 --status`) → 사람 머지
3. 시안 보기: `cd docs/specs && python3 -m http.server 8765` → http://127.0.0.1:8765/FR-1-ui-mockup-1.html

## 막힌 점 / 결정 필요
- 시안 2 레퍼런스 대기 (사용자)

## 주의
- 시안을 바꾸면 움직임도 같이(사용자 12-22). `file://`은 스크립트가 막힘 → 로컬 서버로
- 로컬: BE `local,demo`(develop 코드로 09:16 재시작), FE 5173, 시안 서버 8765
- 과금 LLM 금지. 수준 이름 입문·주니어·숙련
