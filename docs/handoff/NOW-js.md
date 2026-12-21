# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-21 22:31 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-11-refs

## 현재 기능

**UX-11 작업 2 레퍼런스 보강** · 브랜치 `feature/UX-11-refs` (develop fe197ef = #578 머지 뒤) · Opus/medium · PR 전

## 진행
- ✅ #577·#578 머지: 정본 `docs/specs/FR-1-ui.md`, 시안 HTML `docs/specs/FR-1-ui-mockup.html`, 도트 길잡이, 완료 표시
- ✅ 작업 2 웹 레퍼런스 12곳 → 정본 9절 링크 표(9.1 코드 지도·9.2 학습 흐름), 4.7(순서도·부르는 곳/것·실재 파일만), 13절 ①⑤(흐름 길·복습 정거장·첫 오답 힌트·정답 보기=복습 큐)
- ✅ 시안 16장: ⑭ `MapSeq` 순서도 · ⑮ `LearnPath` 흐름 길 · ⑯ `QuizFeedback` 피드백 3상태 (캔버스 + HTML 재생성, 1440px 잘림 0건), 결정로그 1행

## 바로 다음 할 일
1. 커밋·push → PR(`Roadmap: UX-11`, @whans1996) → CI·Codex → 사용자 머지
2. 오늘 남은 작업은 사용자가 정리 중 (새 목록 받으면 그대로)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 시안 원본 `.dc.html`은 scratchpad `fr1/project`(세션 임시)와 `.harness/mockups/fr1-canvas/`(git 밖). HTML은 scratchpad `build_mockup.py`로 다시 만든다 — 세션이 끝나면 스크립트가 사라지니 바꿀 때는 HTML을 직접 고친다
- FR-1 화면 구현·배포는 A(#575). 과금 LLM 금지
