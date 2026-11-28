# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 06:59 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/CD-1a-card-level-view

## 현재 기능

**CD-1a 카드 화면 개편: 카드 상세 내 수준 설명 탭 + 카드 화면 Tailwind 이전** `docs/specs/CD-1a-card-level-view.md` (APPROVED 11-29, /implement 중) · 브랜치 `feature/CD-1a-card-level-view` · 로드맵 CD-1a 11/30~12/02

## 진행

- ✅ AC1~AC8 수준 탭: `utils/conceptLevels.js`(availableLevels·initialLevel·levelContent, 단위 14개), `components/concept/ConceptLevelTabs.vue`(7개), `ConceptDetailView.vue` body 절(수준 글 있으면 "수준별 설명" 탭, 없으면 "쉬운 설명", 화면 테스트 CD-1a 묶음 4개)
- ✅ `BaseTabs.vue`에 `#trigger="{ item }"` 슬롯 추가(기본 label, "내 수준" 배지용, 테스트 1개) → 공통 파일, PR에서 @whans1996 멘션
- ✅ 사용자 선택: SENIOR 탭 이름은 앱 `LEVELS` 라벨 "숙련" (spec AC2·AC6·AC8 문구 수정, 결정로그 새 행)
- ⬜ AC9 Tailwind 이전 12개 파일, AC10 ui-verifier, AC11 회귀, 산출물

## 바로 다음 할 일

1. `frontend/src/__tests__/tailwindMigration.spec.js` 작성 (AC9: 12개 파일 `import.meta.glob(..., { query: '?raw', import: 'default', eager: true })`로 읽어 `<style`·`--color-primary`·`--color-background`·`--space-`·`--radius`·16진 색 없음) → red 확인
2. 작은 컴포넌트부터 이전: `StarRating`·`WishButton`·`CodeBlock`·`MarkdownBody`(렌더러 클래스, F-10 AC14 테스트 유지)·`ConceptCard`(BaseCard)·`ConceptAppearances`·`UserWishes`·`ReviewForm`·`ConceptReviews`·`ConceptFilterBar` → `ConceptListView`·`ConceptDetailView`(BaseButton·BaseBadge). 클래스로 찾는 테스트만 `data-*`로
3. 이전 뒤 BE(local)+FE dev 띄우고 ui-verifier (AC10, 라이트·다크 × 1280·375)

## 막힌 점 / 결정 필요
- 없음. #205 카드 숨김 확인 흡수는 CD-1b spec 때 A와 합의. GMS 키 만료 12/09 18:00

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다.**
- K-2(A, 12/03~)가 ConceptListView·ConceptFilterBar를 고치므로 CD-1a는 12/02까지 머지
- PR "공통 코드 변경": BaseTabs `#trigger` 슬롯, concept 컴포넌트·화면 (@whans1996)
