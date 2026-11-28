# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 07:08 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/CD-1a-card-level-view

## 현재 기능

**CD-1a 카드 화면 개편: 카드 상세 내 수준 설명 탭 + 카드 화면 Tailwind 이전** `docs/specs/CD-1a-card-level-view.md` (APPROVED 11-29, /implement 중) · 브랜치 `feature/CD-1a-card-level-view` · 로드맵 CD-1a 11/30~12/02

## 진행

- ✅ AC1~AC8 수준 탭: `utils/conceptLevels.js`, `components/concept/ConceptLevelTabs.vue`, `ConceptDetailView.vue` body 절. `BaseTabs.vue` `#trigger` 슬롯 추가(공통). SENIOR 탭 이름 "숙련"
- ✅ AC9 `src/__tests__/tailwindMigration.spec.js`(대상 12개 배열이 정본, CD-1b가 이어 붙임) + 12개 파일 scoped 스타일 제거 → Tailwind·토큰. 별점 `text-warning`, 코드 `bg-code-bg`, ConceptCard = RouterLink(a 루트) 안에 BaseCard·BaseBadge, 버튼은 BaseButton
- ✅ AC11 `verify fe` 통과. 클래스로 찾던 테스트만 `data-field`(ConceptCard·상세 rating·리뷰 content)·`data-on`(WishButton)·`data-role="cards"`(목록)로
- ⬜ AC10 ui-verifier, contract-checker, 산출물

## 바로 다음 할 일

1. BE(local) `cd backend && ./gradlew bootRun --args='--spring.profiles.active=local'` + FE `npm run dev` 띄우기. 수준 글 있는 카드: 로컬 mock 분석 초안 `GraphQL API (DGS)`를 관리자 화면에서 공개 (spec 5절)
2. ui-verifier: `/concepts`, `/concepts/{시드 카드}`, `/concepts/{공개한 초안}` × 라이트·다크 × 1280·375 (흰 덩어리·가로 스크롤 없는지)
3. contract-checker(`levels`·`viewerLevel`) → 산출물 06 SC-09·SC-10 스크린샷 `screens/CD-1a-*.png`, 01 K-1 행 "(화면은 CD-1)"→CD-1a → /pr-review

## 막힌 점 / 결정 필요
- 없음. #205 카드 숨김 확인 흡수는 CD-1b spec 때 A와 합의. GMS 키 만료 12/09 18:00

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다.**
- K-2(A, 12/03~)가 ConceptListView·ConceptFilterBar를 고치므로 CD-1a는 12/02까지 머지
- PR "공통 코드 변경": BaseTabs `#trigger` 슬롯, concept 컴포넌트·화면 전체(Tailwind 이전), tailwindMigration.spec.js (@whans1996)
