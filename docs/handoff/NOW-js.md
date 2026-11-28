# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 08:05 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/CD-1b-tailwind-rest

## 현재 기능

**CD-1b B 나머지 화면 Tailwind 이전·다크 확인** `docs/specs/CD-1b-tailwind-rest.md` (**APPROVED** 11-29, /implement 진행 중) · 브랜치 `feature/CD-1b-tailwind-rest` · 로드맵 CD-1b 11/30~12/02 · PR 없음

## 진행

- ✅ AC1·AC2·AC8 커밋 bc4cac6 push (verify fe 통과). 27개 이전, 이전 검사 39개(주석은 빼고 검사)
- 🔨 ui-verifier AC3~AC5·NotFound 실행 중 (BE local·FE dev 띄움). 데이터: 회원 `cd1b-a@example.com`(id 20, 21 팔로우)·`cd1b-b@example.com`(id 21, 글 7 카드 첨부·댓글 2), 비번 `Passw0rd!`
- ⏳ AC6·AC7 관리자 화면: 사용자가 id 20을 ADMIN으로 바꾸는 중 (DB 비번은 .env라 못 읽음)
- ⏳ AC10·AC11 #205: A 답 없음 → 구현 안 함

## 바로 다음 할 일

1. ui-verifier 결과의 시각 문제 수정 → `fix(CD-1b): …` 커밋
2. ADMIN 바뀌면 ui-verifier로 `/admin`, `/admin/concepts`, `/admin/concepts/new`, `/admin/concepts/1/edit` × 라이트·다크 × 1280·375
3. 스크린샷을 `docs/산출물/screens/CD-1b-*.png`로 옮기고 `docs/산출물/06-화면설계서.md` SC-02·03·14~20에 넣기 → spec 체크리스트 ui-verifier·산출물 체크 → /pr-review
4. 끝나면 테스트 데이터 정리(회원 20·21 탈퇴, 글 7 삭제)
5. #205 답이 오면 spec 9절 정리 (동의: AC10 `MySettingsView` 탈퇴 문구, AC11 `AdminConceptEditView` 숨김 confirm, 테스트부터)

## 막힌 점 / 결정 필요
- #205 흡수 합의 대기 (A). AC6 "표 상자 안 가로 스크롤"은 지금 동작(640 미만 카드로 쌓기)을 유지함 → PR에 적기

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다.**
- 공통 파일(Login·Signup·MySettings·UserProfile·FeedItem·AdminConcept*·AdminLayout·AdminHome·NotFound) → PR에서 @whans1996 멘션
