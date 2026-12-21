# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-21 10:33 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-9-block-cards

## 현재 기능

**UX-9 배포 화면 다듬기** · 브랜치 `feature/UX-9-block-cards` · Opus/high · 결정로그 12-21 · 로드맵 UX-9 (12/21~12/22)

## 진행
- ✅ 12-19 UX-6 #555 머지(12/19). 12-21 `deploy-1221` 태그(develop 80fdd28e, #560까지) push·이미지 빌드 ✅ — VM 반영은 사용자가 직접
- ✅ 팀 의견(12-21): 블록·카드 구분 안 됨, 글 많음, 코드 지도 전면 교체
- ✅ ① 전역 블록 구분 커밋 2b2595f: `main.css` bg #f3f2ee·border #dedbd3·border-input #cfccc3·shadow-1 짧은 선+흐림, `RowList framed`(본문 목록 흰 틀, 9개 화면), PostListView 목록 틀, `EmptyState` 흰 바탕. tokens.spec·RowList.spec 갱신. 로드맵·WBS·간트·결정로그·NU-1 spec·frontend/CLAUDE.md

## 바로 다음 할 일
1. 사용자와 배포 화면 한 쪽씩 점검·수정 (사용자가 화면을 짚으면 그 화면 고치기)
2. 코드 지도(`components/analysis/map/*`, `AnalysisStructureTab.vue`) 전면 교체는 사용자가 레퍼런스를 보낸 뒤 (텍스트 시안 제안하지 않기)
3. 글 줄이기는 A UX-8c(`MoreText`, 12/22 밤 머지) 뒤 남은 곳만. A의 UX-8b·8c 브랜치 파일(AnalysisDetailView·셸·interview 등)은 머지 전 건드리지 않기
4. 끝나면 `/pr-review` → PR (Roadmap: UX-9)

## 막힌 점 / 결정 필요
- REL-1 리허설은 A O-1b 뒤, 제출 zip 이름용 지역·반·이름 (사람)

## 주의
- 로컬 BE `local,demo` + DB `vibenote_e2e`(V76, 분석 데이터 없음), FE 5173. 과금 LLM 금지(mock). Gradle 한 번에 하나
- 스크린샷 스크립트: scratchpad `shots.mjs` (sprout 로그인, ROUTES=…)
- stash@{0}(ST-1 시절 sf1-spec)은 건드리지 않음
