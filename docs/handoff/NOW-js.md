# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-15 10:46 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/ST-1-b-screens

## 현재 기능

**ST-1 B 스크린샷 재촬영** · 브랜치 `feature/ST-1-b-screens` (develop c23e331e, #509 머지 뒤) · spec 없음, 로드맵 ST-1 (12/15~12/20) · Opus/medium

## 진행
- ✅ PR #509 머지됨 (12-15)
- ✅ 4ca15b2f 06 화면설계서 스크린샷: `ST-1-SC-10-flow-*`(카드 24 흐름 줄, UC-8 표 아래), `SC-43-samples-*`(SC-43 절), `SC-07-sample-quiz-*`(SC-07 샘플 체험 줄). 옛 `WP-4-SC-36-samples-*`·`WP-4-SC-07-sample-quiz-*`(옛 이름 헤더, 참조 없음) 삭제
- 로컬 준비: 데모 저장소 StudyMate(`data/demo/team-repo/build.mjs`) ZIP을 qa1로 mock 분석 → 분석 11 공개, BE를 `SAMPLE_ANALYSIS_IDS=11`로 실행 중

## 바로 다음 할 일
1. push → PR `docs(ST-1): B 스크린샷 재촬영` (Roadmap: ST-1 (일부), `.harness/pr-ST-1-b-screens.md`, `node scripts/pr-screens.mjs`로 이미지 링크) → Codex·CI → 사람 머지
2. 관리자 흐름 점검: 사용자 준비되면 scratchpad `flow/admin-login.mjs` → `/admin/community-reports`에서 qa2 신고 처리, 끝나면 쿠키 파일 삭제
3. O-1b 뒤 배포 주소 B 화면 확인 → 12/21 REL-1

## 막힌 점 / 결정 필요
- 없음. A에게 전할 것(#509 본문에 적음): 챌린지 상세 이미지 없는 자리 빈칸처럼 보임. 관리자 비밀번호 교체·노출 초대 코드 취소

## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출은 사용자 승인 뒤에만. Gradle 한 번에 하나. stash pop 금지
- 커밋·push·`verify.mjs harness`는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다
- `.env`는 사람이 직접 편집 (`~/.vibenote/.env`). 로컬 `LLM_PROVIDER`는 mock 유지
