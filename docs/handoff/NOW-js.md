# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-14 14:48 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/ST-1-o1a-check

## 현재 기능

**ST-1 #451 O-1a 배포 확인** · 브랜치 `feature/ST-1-o1a-check` (develop f8048184에서, PR #503 머지 뒤) · spec 없음, 로드맵 ST-1 (12/15~12/20) · Opus/medium

## 진행
- ✅ PR #503 (03·06·09) 머지 12-14 14:29 KST
- ✅ 비로그인 B 화면 배포 확인 (`node scripts/ui-check.mjs /concepts /concepts/74 /community /community/3 /users/2 /showcase --base https://waycode-app.duckdns.org --mobile`): 12개 모두 콘솔 에러 없음. 쇼케이스 0개는 배포에 공개 분석이 없어서(`/api/public-analyses` 정상)
- 참고: 배포는 `deploy-1211`(12/10 커밋)이라 develop보다 278커밋 뒤 → UC-6·7 등은 A의 다음 `deploy-*`(O-1b 12/18~20)에서 반영. 배포만의 문제 아님
- ✅ 로그인 화면: 사용자가 관리자 화면에서 1회용 참가자 코드를 만들어 B 계정 가입 → `/dashboard /feed /community/write /concepts/74 /community/3 /me/settings` 데스크톱·모바일 12개 통과, 페이지마다 새로 열어도 로그인 유지, 일반 회원 메뉴만 보임. 배포만의 문제 없음. 로그인 쿠키 파일은 확인 뒤 삭제

## 바로 다음 할 일
1. PR(`Roadmap: ST-1 (일부)`, `Closes #451`): CI 초록·Codex(문서만 생략)이면 사람이 머지
2. 12/20 UC-8 머지 뒤: B 화면 스크린샷 재촬영. 샘플 체험 `SC-43-samples-*`, 참조 없는 옛 `WP-4-SC-36-samples-*`·`WP-4-SC-07-sample-quiz-*` 삭제 (`node scripts/pr-screens.mjs`)
3. O-1b(12/18~20) 최종 배포 뒤 배포 주소에서 B 화면 한 번 더 (같은 방법: 헤드 있는 브라우저로 사람이 로그인 → `ui-check.mjs --base … --storage`)

## 막힌 점 / 결정 필요
- 없음. A에게 전할 것: 관리자 비밀번호가 메신저로 공유됨 → O-1b 전 교체, 평가 봇 "노출 초대 코드 취소" 권고 확인

## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출은 사용자 승인 뒤에만. Gradle 한 번에 하나. stash pop 금지
- 커밋·push·`verify.mjs harness`는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다 (안 붙이면 레인 테스트 4개 실패)
