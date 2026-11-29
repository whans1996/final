# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 19:09 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-267-reka-import

## 현재 기능

**#267 reka-ui 첫 import 느림 → 테스트 사전 번들** (F-29 follow-up, spec 없음) · 브랜치 `feature/issue-267-reka-import` · CD-1b는 PR #269로 11/29 머지 완료

## 진행

- ✅ 원인: `reka-ui` 배럴이 파일 588개를 읽음 (Tabs만은 약 20개). js-home에선 163ms라 재현 안 됨, OneDrive Windows에서 9.6s
- ✅ `frontend/vitest.config.js` `test.deps.optimizer.client` enabled + include `reka-ui`·`vue-router`·`pinia`·`@vue/test-utils` → reka-ui 1파일(60ms), FE 1128개 3회 통과, verify fe 통과 (7c4fa11)
- ✅ `frontend/CLAUDE.md` 테스트 절에 한 줄
- ✅ 로컬 테스트 회원 id 20·21 탈퇴. 글 7은 DB 비번(.env) 때문에 사람이 `DELETE FROM posts WHERE id=7;`

## 바로 다음 할 일

1. `/pr-review` → PR (본문 `Closes #267`, 공통 코드라 @whans1996 멘션, Windows·OneDrive PC에서 pre-push 확인 부탁)
2. 다음 B 항목: LP-1 랜딩 SC-01 (12/03~, SD-1 넘겨주기 대기)

## 막힌 점 / 결정 필요
- 이슈의 "reka-ui만 묶으면 UserMenu·WishButton 깨짐"은 Mac에서 재현 안 됨. 그래서 Vue 계열 라이브러리를 같이 묶음. Windows 확인 필요
- 관리 메뉴 "개념 카드"가 /admin/concepts/new·edit에서 활성 표시 안 됨 (범위 밖)

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다.**
- `feature/issue-241-fe-deps-check`는 하네스(김동환 담당)라 손대지 않음
