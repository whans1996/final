# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-14 14:26 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/ST-1-b-sync-1214

## 현재 기능

**ST-1 B 산출물·배포 확인** · 브랜치 `feature/ST-1-b-sync-1214` (spec 없음, 로드맵 ST-1 12/15~12/20 공통 docs 항목) · **PR #503** (`Roadmap: ST-1 (일부)`, 03·06·09만) · Opus/medium

## 진행
- ✅ 09 EV-3 v3 행, 03 ERD V44 표 5개·V1~V67·테이블 61개, 06 라우트 대조·샘플 체험 SC-36 → SC-43
- ✅ reviewer: 반드시 수정 0, 권장 5 반영 (6e5bf36c: 09 dev 시험 `DS-02-01`·eval 재실행, 03 `R__seed_prereqs.sql` 282쌍·V48·V49 행, 06 SC-21 라우트)
- ✅ PR #503 생성 (12-14), 하네스 검증 통과(TMPDIR 실제 경로 필요)
- ✅ Codex COMPLETE 6e5bf36 (문서만 PR 생략), CI 진행 중
- ⏳ 스크린샷 재촬영: **12/20 UC-8 머지 뒤 한 번에**
- ⏳ #451 O-1a 배포 확인 → 다음 ST-1 PR (새 브랜치)

## 바로 다음 할 일
1. PR #503: Codex COMPLETE + CI 초록이면 사람이 GitHub에서 머지 (완료 표시 커밋 불필요: spec 없음, ST-1은 12/20까지 계속)
2. #451: 사용자가 https://waycode-app.duckdns.org 에 초대 코드로 가입 → SC-09·10·14~18·36 데스크톱·모바일·새로고침·로그인 유지 확인, 새 브랜치 PR에 `Roadmap: ST-1 (일부)`·`Closes #451`
3. 12/20 UC-8 머지 뒤: B 화면 스크린샷 재촬영. 샘플 체험은 `SC-43-samples-{desktop,mobile}.png`로 찍어 06 SC-43 절에 넣고 참조 없는 옛 `WP-4-SC-36-samples-*`·`WP-4-SC-07-sample-quiz-*` 삭제 (`node scripts/pr-screens.mjs`)

## 막힌 점 / 결정 필요
- #451은 초대 코드가 필요(사용자가 A에게 받음). 원문은 어디에도 적지 않는다

## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출은 사용자 승인 뒤에만. Gradle 한 번에 하나. stash pop 금지
- 커밋·push·`verify.mjs harness`는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다 (안 붙이면 레인 테스트 4개 실패)
