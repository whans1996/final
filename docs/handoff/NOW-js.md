# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 06:53 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/CD-1a-card-level-view

## 현재 기능

**CD-1a 카드 화면 개편: 카드 상세 내 수준 설명 탭 + 카드 화면 Tailwind 이전** `docs/specs/CD-1a-card-level-view.md` (**APPROVED 11-29**) · 브랜치 `feature/CD-1a-card-level-view` · 로드맵 CD-1a 11/30~12/02

## 진행

- ✅ NT-1 PR #264 머지됨 (develop 6374ec5)
- ✅ /spec CD-1a 초안: AC1~11 (수준 탭 규칙 AC1~8, Tailwind 이전 12개 파일 AC9, 라이트·다크 ui-verifier AC10, 기존 테스트 회귀 AC11). API·DB 변경 없음
- ✅ 사용자 선택 반영: CD-1 → CD-1a(11/30~12/02)·CD-1b(12/03~12/05) 분할, 탭 + 처음은 내 수준, 비로그인 입문, 선택 저장 안 함
- ✅ 같이 고친 문서(미커밋): 로드맵 CD-1a·CD-1b 행, 04-WBS·05-간트 행, 01 K-1 행, 기획서 7.4 5번, F-29a 범위 밖 줄, 결정로그 새 행

## 바로 다음 할 일

1. (완료) spec 승인 커밋·push
2. PR 때 @whans1996 멘션 (로드맵 행 변경·concept 공통 파일·#205 흡수 제안)
3. `/clear` 후 `/implement CD-1a`: `utils/conceptLevels.js` 단위 테스트(AC1~7)부터 → `ConceptLevelTabs.vue` → 상세 화면 → `src/__tests__/tailwindMigration.spec.js`(AC9) → 12개 파일 이전

## 막힌 점 / 결정 필요
- 없음. #205 카드 숨김 확인 흡수는 CD-1b spec 때 A와 합의 (지금 담당 A·AM-1). GMS 키 만료 12/09 18:00

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다.**
- K-2(A, 12/03~)가 ConceptListView·ConceptFilterBar를 고치므로 CD-1a는 12/02까지 머지
