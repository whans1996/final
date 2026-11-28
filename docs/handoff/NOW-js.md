# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 07:28 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/CD-1a-card-level-view

## 현재 기능

**CD-1a 카드 화면 개편: 카드 상세 내 수준 설명 탭 + 카드 화면 Tailwind 이전** `docs/specs/CD-1a-card-level-view.md` (DONE 표시, 머지 대기) · 브랜치 `feature/CD-1a-card-level-view` · PR #265 · 로드맵 CD-1a 11/29

## 진행

- ✅ AC1~AC11, contract-checker 0건, verify all, reviewer 권장 5건 반영
- ✅ PR #265: CI 초록, Codex ✅ 5fe1418 (지적 없음)
- ✅ 완료 표시: spec DONE, 로드맵·WBS·간트 CD-1a 11/29, CD-1b 11/30~12/02로 당김

## 바로 다음 할 일

1. 사용자가 GitHub에서 PR #265 머지 (상대 PR이 먼저 머지되면 `git merge origin/develop` → push → CI 재확인)
2. 머지 뒤 `/clear` → `/pickup` → `/spec CD-1b` (나머지 B 화면 Tailwind 이전: 커뮤니티·팔로우·피드·로그인·가입·설정·프로필·관리자 카드. `src/__tests__/tailwindMigration.spec.js` 대상 배열에 이어 붙임. #205 카드 숨김 확인은 A와 합의되면 흡수)

## 막힌 점 / 결정 필요
- 없음. GMS 키 만료 12/09 18:00

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다.**
- K-2(A, 12/03~)가 ConceptListView·ConceptFilterBar를 고치므로 PR #265는 12/02까지 머지
- 로컬 DB에 ui 확인용 테스트 회원 `cd1a-ui@example.com`이 남아 있음 (리뷰는 지움)
