# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-14 11:26 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/ST-1-b-sync-1214

## 현재 기능

**ST-1 B 산출물·배포 확인** · 브랜치 `feature/ST-1-b-sync-1214` (spec 없음, 로드맵 ST-1 12/15~12/20 공통 docs 항목) · PR 아직 없음 · Opus/medium

## 진행
- ✅ EV-3 PR #502 머지 12-14 11:02 KST (로드맵 끝 날짜 12-14와 같아 고칠 것 없음)
- ✅ 09 데이터셋: EV-3 v3 평가 실행 기록 행·작성 상태 줄 (5bbb6175)
- ⏳ 03 ERD·Schema.sql: develop은 V66까지 이미 반영. A UC PR(#495~#501, 쌓인 브랜치)이 V67 `job_started_at`을 더함 → 머지 뒤 V67 행·그림·`node scripts/export-schema.mjs`(Docker)
- ⏳ 06 화면설계서·스크린샷 재촬영: UC-5·UC-9가 화면·라우트를 바꿈 → 머지 뒤 라우트 대조·B 화면 재촬영(`docs/산출물/screens/`, `node scripts/pr-screens.mjs`)
- ⏳ #451 O-1a: A에게 초대 코드(저장소 밖) 받아 https://waycode-app.duckdns.org 가입 → B 화면(카드·소셜) 데스크톱·모바일·새로고침·로그인 유지 확인, 배포만의 문제는 follow-up 이슈

## 바로 다음 할 일
1. UC PR 머지 확인(`gh pr list --author whans1996`) → `git merge origin/develop`
2. 03-ERD.md 이력 표에 V67 행(812행 근처 V65·V66 형식) + 작성 상태 줄 · Schema.sql 재생성
3. 06-화면설계서.md: `frontend/src/router/index.js`와 SC 목록 대조, B 화면 스크린샷 재촬영
4. #451 확인 결과를 담아 PR (본문 `Roadmap: ST-1`, `Closes #451`)

## 막힌 점 / 결정 필요
- #451은 초대 코드가 필요(사용자가 A에게 받음). 원문은 어디에도 적지 않는다

## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출은 사용자 승인 뒤에만. Gradle 한 번에 하나. stash pop 금지
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다
