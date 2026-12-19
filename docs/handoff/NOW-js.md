# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-19 17:56 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/common-progress-1220

## 현재 기능

**주간 `/progress` (12/20분을 12/19에)** · 브랜치 `feature/common-progress-1220` · Opus/medium
- 사용자 지시(12-19): 머지 직전까지 스스로 진행, 사용자는 머지만. 20분마다 보고(시각·진행률·끝 예상·PR 통과·머지 시각), cron 매시 7·27·47분 "자동 재개 progress-1220"

## 진행
- ✅ develop 받기(AU-1 #549·NU-3 #536), B 영역 화면 로컬 재점검(데스크톱·모바일 에러 0), A에게 PR #549 댓글(배포 태그·06 재촬영)
- ✅ `docs/진행현황.md` 12-19판, WBS·간트 실적(EV-3·PL-2·ST-1 ✅, O-1b 🟡, 5절), 로드맵 ST-1 끝 12/18
- ✅ 작업로그 W4 보관(39개), 07 재생성, Schema.sql 변경 없음(V71·66개)
- 🔨 커밋·push → PR "docs: 진행현황 갱신 (W5)" → CI 초록 → 사용자 머지

## 바로 다음 할 일
1. PR CI 초록 확인(`gh pr checks <PR>`), 자동 리뷰 지적이 달리면 읽고 판단. 끝나면 cron 지우고(CronList → CronDelete) 완료 보고
2. 머지 뒤 develop 받기. 다음은 12/21~12/24 REL-1 (A와 공통): 리허설 2회(`node scripts/demo.mjs --demo …`, 사전 분석 ID·DEMO_PASSWORD는 A O-1b 뒤), 06 바뀐 화면 재촬영(UX-1·AU-1), 보고서 `docs/산출물/10-최종보고서.md`, 발표 자료, 07·Schema.sql 재생성, 제출 zip, GitLab push는 사람

## 막힌 점 / 결정 필요
- REL-1 리허설은 A O-1b(최종 배포·사전 분석, ~12/20) 뒤
- 제출 zip 이름용 지역·반·이름 (사람)

## 주의
- 로컬 BE(8080, local 프로필) 실행 중, FE 5173 실행 중. `.harness/auth.json`은 로컬 테스트 계정(uicheck…@example.com)으로 새로 만듦
- stash@{0}(ST-1 시절 sf1-spec)은 건드리지 않음
- 과금 LLM 금지(mock). eval 내용 기록 금지. Gradle 한 번에 하나
