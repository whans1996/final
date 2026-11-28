# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 07:12 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/CD-1a-card-level-view

## 현재 기능

**CD-1a 카드 화면 개편: 카드 상세 내 수준 설명 탭 + 카드 화면 Tailwind 이전** `docs/specs/CD-1a-card-level-view.md` (APPROVED 11-29, 구현 완료 → /pr-review 전) · 브랜치 `feature/CD-1a-card-level-view` · 로드맵 CD-1a 11/30~12/02

## 진행

- ✅ AC1~AC8 수준 탭 (`utils/conceptLevels.js`·`ConceptLevelTabs.vue`·상세 body 절, `BaseTabs` `#trigger` 슬롯)
- ✅ AC9 `src/__tests__/tailwindMigration.spec.js` + 12개 파일 Tailwind 이전 (1d159d1)
- ✅ AC11 `verify fe` 통과 (클래스 선택자 → `data-field`·`data-on`·`data-role`)
- ✅ AC10 ui-verifier 12조합 문제 0건 (수준 탭은 `/api/concepts/85` 응답에 예시 글을 넣어 확인. 로그인 리뷰 폼·별점 입력의 다크는 auth.json 만료로 미확인)
- ✅ contract-checker 불일치 0건, 화면 설계서 SC-09·SC-10 설명·스크린샷 `screens/CD-1a-*.png`

## 바로 다음 할 일

1. `/pr-review` (새 세션 권장): verify all → reviewer → PR 생성. PR 본문 "공통 코드 변경"에 BaseTabs `#trigger`, concept 컴포넌트·화면 전체, tailwindMigration.spec.js → @whans1996 멘션, `Roadmap: CD-1a`
2. (선택) 로그인한 `.harness/auth.json`을 새로 만들면 리뷰 폼 textarea·별점 입력 다크를 한 번 더 확인

## 막힌 점 / 결정 필요
- 없음. #205 카드 숨김 확인 흡수는 CD-1b spec 때 A와 합의. GMS 키 만료 12/09 18:00

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다.**
- K-2(A, 12/03~)가 ConceptListView·ConceptFilterBar를 고치므로 CD-1a는 12/02까지 머지
