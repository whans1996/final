# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 19:24 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-267-reka-import

## 현재 기능

**#267 reka-ui 첫 import 느림 → 테스트 사전 번들** (F-29 follow-up, spec 없음) · 브랜치 `feature/issue-267-reka-import` · CD-1b는 PR #269로 11/29 머지 완료

## 진행

- ✅ 원인: `reka-ui` 배럴이 파일 588개를 읽음 (Tabs만은 약 20개). js-home에선 163ms라 재현 안 됨, OneDrive Windows에서 9.6s
- ✅ `frontend/vitest.config.js` `test.deps.optimizer.client` enabled + include `['reka-ui']`만 (reviewer: vue는 vitest가 항상 빼고, test-utils는 Vue 런타임 복사본을 끌고 옴) → FE 1128개 통과 (3361ad0)
- ✅ `frontend/CLAUDE.md` 테스트 절에 한 줄
- ✅ 로컬 테스트 회원 id 20·21 탈퇴. 글 7(로컬 DB)은 남겨 둠 (영향 없음)

## 바로 다음 할 일

1. PR #270: CI 초록·Codex ✅ 4d356bf. 사람이 GitHub에서 머지 (wip 없음). 머지 전 develop에 새 머지가 있으면 `git merge origin/develop` → push. @whans1996의 Windows·OneDrive 확인 결과가 오면 통과 시 `gh issue close 267`, 실패 시 이슈 대안(첫 테스트가 라우트 컴포넌트를 `it` 안에서 lazy import하지 않게)으로 새 브랜치
2. 다음 B 항목: LP-1 랜딩 SC-01 (12/03~, SD-1 넘겨주기 대기)

## 막힌 점 / 결정 필요
- 이슈의 "reka-ui만 묶으면 UserMenu·WishButton 깨짐"은 Mac에서 재현 안 됨 → Windows 확인 전까지 #267 닫지 않음
- 관리 메뉴 "개념 카드"가 /admin/concepts/new·edit에서 활성 표시 안 됨 (범위 밖)

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다.**
- `feature/issue-241-fe-deps-check`는 하네스(김동환 담당)라 손대지 않음
