# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-19 18:30 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-2-fe-recheck

## 현재 기능

**UX-2 AU-1 뒤 FE 재점검·수정** · 브랜치 `feature/UX-2-fe-recheck` · 로드맵 UX-2 (B, 12/19~12/20) · Opus/high · spec 없음(결정로그 12-19 두 행이 기준)

## 진행
- ✅ 시연 DB(`vibenote_e2e`, BE `local,demo`)에 민준 계정 mock 분석 #1 → A 화면 1440·375 × 라이트·다크 점검(콘솔 에러·가로 넘침 0)
- ✅ 고침 6개(커밋 c14c8cb·1f52a36): 파일 목록 이름·폴더 두 줄 / 결과 바 "분석 완료" 한 번 / 공부용 지도 글자 자르기·넘침 안내 / 대시보드 py-8 / 줄 번호 칸 h-8 / 프로젝트 뒤로 링크 "← 내 프로젝트"
- ✅ verify fe 통과, `demo.mjs --ci` 6/6, 06 화면설계서 UX-2 절 + 사진 5장(커밋 전), PR 본문 `.harness/pr-UX-2.md`
- 🟡 /pr-review 2단계: verifier(all)·reviewer 실행 중

## 바로 다음 할 일
1. verifier·reviewer 결과 반영 → 06·사진 커밋 → push → `gh pr create --base develop --title "fix(UX-2): AU-1 뒤 FE 재점검 …" --body-file .harness/pr-UX-2.md` (SCREENS 자리는 `node scripts/pr-screens.mjs UX-2` 출력으로)
2. Codex 루프(`node scripts/codex-review.mjs <PR> --request --wait --status` 백그라운드) → CI 초록 → 사용자 머지 → 완료 표시(로드맵 UX-2 끝 날짜)
3. 12/21~ REL-1

## 막힌 점 / 결정 필요
- 없음 (사용자 1시간 부재 중 자율 진행 승인)
- 미룬 것: 지도 거꾸로 연결 선 얽힘, AU-1 AC55 관리자 메뉴

## 주의
- 로컬 BE는 `local,demo` + DB `vibenote_e2e`로 떠 있음(평소 dev DB 아님). 민준 데모 비밀번호는 data/demo/README.md 공개 값
- 과금 LLM 금지(mock). Gradle 한 번에 하나. stash@{0} 건드리지 않음
