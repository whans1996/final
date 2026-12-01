# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-01 15:02 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-303-zero-participant-delete-text

## 현재 기능

**#303 F-24 참여자 0명 삭제 확인 문구** · 브랜치 `feature/issue-303-zero-participant-delete-text` · 기능 사이 이슈 처리 (B 빈 기간 ~12/09) · PR 전

## 진행

- ✅ PR #304(ST-1 일부 B 산출물) 12/01 머지
- ✅ `AdminChallengeListView.vue` 삭제 대화상자: `participantCount > 0`이면 기존 문구, 0이면 "참여자가 없어 이 챌린지만 지워집니다. 되돌릴 수 없습니다."
- ✅ `src/views/__tests__/AdminChallengeListView.spec.js`에 "AC12 참여자가 0명이면…" 테스트(red→green, 12개 통과)
- ✅ F-24 spec AC12에 0명 문구·테스트 경로 정정, 06 SC-21 설명 반영 (커밋 315f8b4, `Closes #303`)

## 바로 다음 할 일

1. `/pr-review`로 PR 열기 (Roadmap 줄 없음 또는 이슈 처리, `Closes #303`, 공통 파일(.vue·spec.js) 변경이라 @whans1996 멘션) → CI·Codex → 머지
2. PR #301(상대 F-26b) 리뷰 요청 확인, #267 상대 답 오면 닫기
3. 12/08 A→B E-2 넘겨받기 → EV-2 준비, 12/10 K-3d 넘겨받기 → SF-2 (`docs/specs/SF-1-seed-review-batch1.md` 9절 ③ 형식)
4. ST-1(12/15~) B 화면 재촬영 때 SC-21 삭제 확인(0명) 스크린샷도 다시 찍기

## 막힌 점 / 결정 필요

- 없음

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- Playwright 촬영: refresh 쿠키는 1회용. 첫 이동은 `networkidle`까지 기다리고 이동마다 storageState 저장
- SF-2도 SF-1 부록 형식과 작업표(`.harness/sf1/` 방식, `build.mjs` 뒤 반드시 `fill.mjs`)를 쓴다
