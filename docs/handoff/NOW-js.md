# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 08:14 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/CD-1b-tailwind-rest

## 현재 기능

**CD-1b B 나머지 화면 Tailwind 이전·다크 확인** `docs/specs/CD-1b-tailwind-rest.md` (**APPROVED** 11-29, 구현 끝 → /pr-review 전) · 브랜치 `feature/CD-1b-tailwind-rest` · 로드맵 CD-1b 11/30~12/02 · PR 없음

## 진행

- ✅ AC1·AC2·AC8 bc4cac6 (27개 이전, 이전 검사 39개, verify fe 통과)
- ✅ AC3~AC7 ui-verifier: 일반 15·관리자 8 라우트 × 라이트·다크 × 1280·375. 관리자 표 전체 탭 넘침 수정 e6db7f1
- ✅ 화면 설계서 SC-02·03·14~20 스크린샷 23장 (vite preview 빌드본) 5e1cc41
- ⏳ AC10·AC11 #205: A 답 없음 → 구현 안 함

## 바로 다음 할 일

1. `/clear` → `/pr-review` (Opus/high): verify all, reviewer(AC8·AC9 diff 확인), contract-checker(API 변경 없음). PR 본문에 @whans1996 멘션(공통 파일), AC6 표 동작, AC10·11 미흡수 적기
2. #205 답이 오면 spec 9절 정리 (동의: AC10 `MySettingsView` 탈퇴 문구, AC11 `AdminConceptEditView` 숨김 confirm, 테스트부터 / 거절: AC10·11 삭제)
3. PR 머지 뒤 로컬 테스트 데이터 정리: 회원 `cd1b-a@example.com`(id 20, ADMIN으로 바꿈)·`cd1b-b@example.com`(id 21) 탈퇴, 글 7 삭제 (비번 `Passw0rd!`)

## 막힌 점 / 결정 필요
- #205 흡수 합의 대기 (A)
- 관리 메뉴 "개념 카드"가 /admin/concepts/new·edit에서 활성 표시 안 됨 (이전 전에도 같음, 범위 밖 → 필요하면 이슈)

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다.**
- 공통 파일(Login·Signup·MySettings·UserProfile·FeedItem·AdminConcept*·AdminLayout·AdminHome·NotFound) → PR에서 @whans1996 멘션
- 로컬에 BE(8080)·FE dev(5173)·vite preview(4173)를 띄워 둠
