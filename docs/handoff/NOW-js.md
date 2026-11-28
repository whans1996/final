# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 07:57 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/CD-1b-tailwind-rest

## 현재 기능

**CD-1b B 나머지 화면 Tailwind 이전·다크 확인** `docs/specs/CD-1b-tailwind-rest.md` (**APPROVED** 11-29, /implement 진행 중) · 브랜치 `feature/CD-1b-tailwind-rest` · 로드맵 CD-1b 11/30~12/02 · PR 없음

## 진행

- ✅ AC1 `tailwindMigration.spec.js` 39개 (red 27개 확인 → green). 주석의 이슈 번호(#206)가 16진 색으로 잡혀 주석을 빼고 검사
- ✅ AC2·AC8 27개 파일 이전 (BaseButton·BaseBadge·FormField, 테스트 선택자는 `data-*`·`[data-field=x] [data-error]`). 패널 없는 필터 탭(BoardTabs·상태 탭·팔로우 탭·본문 편집/미리보기)·라디오 묶음·글자 버튼은 토큰 클래스 + 이유 주석
- ⏳ AC10·AC11 #205: A 답 없음 (11-29 확인) → 구현 안 함

## 바로 다음 할 일

1. verify fe 초록 확인 뒤 `feat(CD-1b): AC1·AC2·AC8 …` 정식 커밋·push (wip 3개 위)
2. ui-verifier AC3~AC7: BE local + FE dev 띄우고 데이터(회원 2명 팔로우·첨부 글·댓글·ADMIN) 만든 뒤 화면 × 라이트·다크 × 1280·375. 끝나면 데이터 삭제
3. 산출물 `docs/산출물/06-화면설계서.md` SC-02·03·14~20 스크린샷 `screens/CD-1b-*.png` → /pr-review
4. #205 답이 오면 spec 9절 정리 (동의: AC10 MySettingsView 탈퇴 문구, AC11 AdminConceptEditView 숨김 confirm 테스트부터)

## 막힌 점 / 결정 필요
- #205 흡수 합의 대기 (A). AC6 "표 상자 안 가로 스크롤"은 지금 동작(640 미만 카드로 쌓기)을 유지함 → PR에 적기

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다.**
- 공통 파일(Login·Signup·MySettings·UserProfile·FeedItem·AdminConcept*·AdminLayout·AdminHome·NotFound) → PR에서 @whans1996 멘션
- 로컬 DB에 테스트 회원 `cd1a-ui@example.com`이 남아 있음 (ui 확인에 재사용 가능)
