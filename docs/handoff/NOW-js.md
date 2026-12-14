# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-14 14:21 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/ST-1-b-sync-1214

## 현재 기능

**ST-1 B 산출물·배포 확인** · 브랜치 `feature/ST-1-b-sync-1214` (spec 없음, 로드맵 ST-1 12/15~12/20 공통 docs 항목) · PR 아직 없음 · Opus/medium

## 진행
- ✅ 09: EV-3 v3 평가 실행 기록 행·작성 상태 (5bbb6175), develop 합치기 충돌(UC-7 행) 해결 b6c2c6c5
- ✅ 03: V44 학습 루프 표 5개(learning_days·learning_reads·concept_prerequisites·user_questions·self_explanations) 그림·테이블 목록 추가, V1~V67·테이블 61개 (ba8c3510). Schema.sql은 A가 UC-1에서 V67로 재생성해 둠, 그림·목록이 Schema.sql 61개와 일치
- ✅ 06: 라우트 대조(404 말고 모두 있음), 샘플 체험 SC-36 → SC-43 (쇼케이스 SC-36이 먼저 머지, a36da248)
- ⏳ 스크린샷 재촬영: **12/20 UC-8 머지 뒤 한 번에** (12-14 사용자 선택. UC-9가 B view 8개·공통 13개를 바꿨고 UC-2·3·8이 더 바꿈)
- ⏳ #451 O-1a: 초대 코드(저장소 밖)로 https://waycode-app.duckdns.org 가입 → B 화면(카드·소셜) 데스크톱·모바일·새로고침·로그인 유지 확인

## 바로 다음 할 일
1. #451: 사용자가 가입하면 배포 주소에서 SC-09·10·14~18·36 확인, 배포만의 문제는 follow-up 이슈
2. PR 본문: `Roadmap: ST-1`, `Closes #451`(배포 확인을 담을 때), 공통 산출물 변경이라 @whans1996 멘션
3. 12/20 UC-8 머지 뒤: B 화면 스크린샷 재촬영(`docs/산출물/screens/`, `node scripts/pr-screens.mjs`)

## 막힌 점 / 결정 필요
- #451은 초대 코드가 필요(사용자가 A에게 받음). 원문은 어디에도 적지 않는다

## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출은 사용자 승인 뒤에만. Gradle 한 번에 하나. stash pop 금지
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다
