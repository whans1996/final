# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-19 18:12 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-2-fe-recheck

## 현재 기능

**UX-2 AU-1 뒤 FE 재점검·수정** · 브랜치 `feature/UX-2-fe-recheck` · 로드맵 UX-2 (B, 12/19~12/20) · Opus/high · spec 없음(UX-1처럼 점검 항목, 결정로그 12-19)

## 진행
- ✅ 12-19 로드맵·WBS·간트·결정로그에 UX-2 행 추가 (사용자 승인, 1시간 자율 진행 지시)
- 🟡 BE local(mock) 기동 → 38개 라우트 1440·375 × 라이트·다크 점검 (AU-1이 바꾼 A 화면 위주)

## 바로 다음 할 일
1. `node scripts/ui-check.mjs <routes> --storage .harness/auth.json --mobile` 로 화면 사진 → 어색한 것 목록을 `.harness/review/ux2.md`에 적기
2. 목록대로 FE 수정(테스트 먼저), `node scripts/verify.mjs fe`, ui-verifier
3. `/pr-review` → PR (REL-1 리허설 12/21 전 머지)

## 막힌 점 / 결정 필요
- 없음 (사용자 1시간 부재, 추천안대로 진행)
- REL-1 리허설은 A O-1b 뒤, 제출 zip 이름용 지역·반·이름 (사람)

## 주의
- 과금 LLM 금지(mock). eval 내용 기록 금지. Gradle 한 번에 하나
- stash@{0}(ST-1 시절 sf1-spec)은 건드리지 않음
- AU-1 미룬 것: AC55 관리자 메뉴 하나로(AdminLayout 테스트 15개), 3D 층 판 각도
