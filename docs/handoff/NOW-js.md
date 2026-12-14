# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-14 18:28 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/ST-1-b-flow-check

## 현재 기능

**ST-1 B 흐름 점검·FE 수정** · 브랜치 `feature/ST-1-b-flow-check` (develop 8ef8c399에서) · spec 없음, 로드맵 ST-1 (12/15~12/20) · Opus/medium · `/pr-review` 진행 중

## 진행
- ✅ B 흐름 Playwright 점검(로컬 mock, qa1·qa2-1214@example.com, 1280·375): 콘솔 에러·4xx/5xx 없음
- ✅ **PR #509** `fix(ST-1): 카드 요약 백틱·추천 이유·첨부 검색` — 커밋 7262799a(InlineMarkdown 8곳)·e32c42d6(PersonRow·AttachmentPicker)·b01ed4f6(리뷰 권장 테스트)·e8b128e8(06 SC-09·SC-15 스크린샷)
- ✅ verify all 통과, reviewer 반드시 수정 없음, **Codex ✅ e8b128e**, CI Frontend ✅. E2E 스모크(필수 아님) ❌는 CI가 Gradle 의존성을 못 받아서(Could not find spring-boot-loader-tools, #480 계열) — 코드와 무관
- 관리자 로그인 헬퍼: scratchpad `flow/admin-login.mjs`(헤드 있는 창, 5분) — 사람 응답이 없어 시간 초과, 저장된 쿠키 없음

## 바로 다음 할 일
1. 사람이 GitHub에서 PR #509 머지 (Roadmap: ST-1 (일부)라 로드맵 날짜 변경 없음)
2. 관리자 흐름 점검: 사용자 준비되면 `node admin-login.mjs`로 창 띄움 → 로컬 관리자 로그인 → `admin-auth.json`으로 `/admin/community-reports`에서 qa2가 신고한 글 처리, 확인 뒤 쿠키 파일 삭제
3. 12/20 UC-8 뒤 스크린샷 재촬영, O-1b 뒤 배포 주소 B 화면 확인

## 막힌 점 / 결정 필요
- 없음. A에게 전할 것(PR 본문에 적음): 챌린지 상세 이미지 없는 자리 빈칸처럼 보임. 관리자 비밀번호 교체·노출 초대 코드 취소

## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출은 사용자 승인 뒤에만. Gradle 한 번에 하나. stash pop 금지
- 커밋·push·`verify.mjs harness`는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다
- `.env`는 사람이 직접 편집 (`~/.vibenote/.env`, `OPENAI_API_KEY`). 로컬 `LLM_PROVIDER`는 mock 유지
