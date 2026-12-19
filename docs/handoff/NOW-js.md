# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-19 22:04 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-6-concept-backlink

## 현재 기능

**UX-6 개념 카드 상세 뒤로 링크** · 브랜치 `feature/UX-6-concept-backlink` · Opus/medium · 결정로그 12-19

## 진행
- ✅ 12-19 UX-3 #552·UX-4 #553·UX-5 #554 머지 (모두 12/19 KST)
- ✅ UX-6: `ConceptDetailView` 직접 연 경우 `BackLink :to="'/concepts'"`(링크), 앱 안에서 왔으면 `router.back()` 버튼. `goBack` 지움. 테스트 `WP-12b AC18 직접 열었으면…`에 `<a href="/concepts">` 확인 추가. `verify fe` ✅
- ✅ 로드맵·WBS·간트·결정로그 UX-6 행, PR #555 열고 완료 표시(12/19)

## 바로 다음 할 일
1. PR #555 CI·Codex 확인 → 사용자 머지 (`node scripts/codex-review.mjs 555`)
2. 12/21~ REL-1: 보고서 `docs/산출물/10-최종보고서.md` 먼저, 리허설은 A O-1b 뒤. 06 재촬영은 UX-1~6 바뀐 화면만

## 막힌 점 / 결정 필요
- REL-1 리허설은 A O-1b 뒤, 제출 zip 이름용 지역·반·이름 (사람)

## 주의
- 로컬 BE `local,demo` + DB `vibenote_e2e`, FE 5173. 과금 LLM 금지(mock). Gradle 한 번에 하나
- pre-push vitest가 멈추면(25분+) 프로세스 끄고 다시 push
- stash@{0}(ST-1 시절 sf1-spec)은 건드리지 않음
