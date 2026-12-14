# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-14 14:41 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/ST-1-o1a-check

## 현재 기능

**ST-1 #451 O-1a 배포 확인** · 브랜치 `feature/ST-1-o1a-check` (develop f8048184에서, PR #503 머지 뒤) · spec 없음, 로드맵 ST-1 (12/15~12/20) · Opus/medium

## 진행
- ✅ PR #503 (03·06·09) 머지 12-14 14:29 KST
- ✅ 비로그인 B 화면 배포 확인 (`node scripts/ui-check.mjs /concepts /concepts/74 /community /community/3 /users/2 /showcase --base https://waycode-app.duckdns.org --mobile`): 12개 모두 콘솔 에러 없음. 쇼케이스 0개는 배포에 공개 분석이 없어서(`/api/public-analyses` 정상)
- 참고: 배포는 `deploy-1211`(12/10 커밋)이라 develop보다 278커밋 뒤 → UC-6·7 등은 A의 다음 `deploy-*`(O-1b 12/18~20)에서 반영. 배포만의 문제 아님
- ⏳ 로그인 화면(SC-16 글쓰기·SC-17 피드)·새로고침·로그인 유지: 초대 코드 대기 (사용자가 A에게 Mattermost DM으로 요청, 12-14)

## 바로 다음 할 일
1. 코드를 받으면 로그인 창 다시 띄우기: `node <scratchpad>/deploy-login.mjs "$PWD" .harness/auth-deploy.json` (headed Chromium, 사람이 가입·로그인 → 쿠키만 저장, .harness는 gitignore). 스크립트가 없으면 ui-check.mjs의 playwright 로드 방식으로 다시 작성
2. `node scripts/ui-check.mjs /community/write /feed /concepts/74 /users/<내 id> --base https://waycode-app.duckdns.org --storage .harness/auth-deploy.json --mobile` + 새로고침 뒤 로그인 유지 확인
3. 결과를 06 또는 PR 본문에 적고 PR(`Roadmap: ST-1 (일부)`, `Closes #451`). 배포에서만 생기는 문제는 follow-up 이슈
4. 12/20 UC-8 머지 뒤: B 화면 스크린샷 재촬영. 샘플 체험 `SC-43-samples-*`, 참조 없는 옛 `WP-4-SC-36-samples-*`·`WP-4-SC-07-sample-quiz-*` 삭제

## 막힌 점 / 결정 필요
- 초대 코드는 A가 저장소 밖으로 준다. 원문은 어디에도 적지 않는다. 평가 봇이 "노출 초대 코드 취소"를 권고 → A에게 취소 여부 같이 물음

## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출은 사용자 승인 뒤에만. Gradle 한 번에 하나. stash pop 금지
- 커밋·push·`verify.mjs harness`는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다 (안 붙이면 레인 테스트 4개 실패)
