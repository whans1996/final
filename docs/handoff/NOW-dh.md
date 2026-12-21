# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-21 17:14 · 작업자: whans1996 · PC: dh-ssafy · 브랜치: feature/REL-1-rehearsal

## 현재 기능

**REL-1 리허설·보고서·발표·제출** (12/21~12/24, 공통) · 브랜치 `feature/REL-1-rehearsal` · PR 없음 · 지금 단계: **재배포·사전 분석 ①#8·②#11 끝 → minjun 팀·리허설 1**

## 진행

- [x] 12/21 14:53 VM 재배포 `deploy-1221b`(develop 47af9b9, P0 #560 + UX-8): Flyway 11개 적용 → v77, 세 컨테이너 healthy, 사이트 200. VM 접속은 dh-ssafy에도 gcloud 설치(`gcloud.cmd compute ssh whans@waycode --zone asia-northeast3-c --tunnel-through-iap`, 저장소 `/home/whans/final`). 원래 env는 VM `deploy/.env.bak-1221`
- [x] 15:05 앱 브라우저(시연 계정): #8 "흐름 만들기"(실제 LLM) → 흐름 4개(로그인·회원가입·스터디 삭제·스터디 참가), 흐름 하나 4단계·시퀀스도·코드 형광펜 정상. 옆 메뉴 네 묶음(UX-8c) 정상. #9는 `full_analysis=0`이라 흐름 목록 `OFF`(버튼 없음, 예전 탭 화면) — 장면 7은 구조 탭 실행 흐름 겹치기라 영향 없음. #9 스택에 JPA·H2가 그대로(12-20 분석, P0 전)
- [x] 15:30 ② 재분석 **#11** (이 저장소 develop, 입문, 중점 같음, 모든 파일 해설): 스택 JPA·H2 없음 ✅, 흐름 5개(초대 코드 생성·삭제·로그아웃·모든 기기 로그아웃·분석 생성, 로그인 없음), 실행 흐름 `POST /api/auth/login` DONE, 공개 → `SAMPLE_ANALYSIS_IDS=8,11` → preflight ⚠️ 1(태그 오탐). EXPLAIN(선별 밖 ~1,670파일, 분당 15개·약 2시간)은 15:40 VM env `ANALYSIS_FULL_EXPLAIN=false`+재기동으로 끔 → #11 전체 실행 FAILED·INTERRUPTED(DIGEST 1999·ROUTE·FLOWS 5·EMBED 끝, EXPLAIN 53). **대기 중**: 다음에 주인 화면 코드 지도 > 다른 보기 > 층별로 보기 > "빠진 것 다시 채우기"를 누르면 EXPLAIN SKIPPED로 마무리(MODULE 3개 등 재시도). #9는 공개로 남음
- [x] 12/21 오후 **흐름 재설계 인터뷰** (이 브랜치, 미커밋 문서): 관련 서비스 조사 보고서(로컬 `.harness/reports/왜이코드 연관 서비스 조사.md`) → 기획서 **7.12 결정 1~23**·Phase 10 행·결정로그 12-21 행. 핵심: 방 네 개 route·체험 뒤 가입·말풍선 도움말·챗봇 서랍·RAG(코드+카드+학습 기록)·답변↔코드 대조·OpenAI 받아쓰기·팀 집계 기본·작성×이해 혼합·뉴스(HN·블로그)·주 지표 "설명할 수 있는 흐름 n/5". **발표 전 전부, 되돌리기 스위치 없음**(사용자 선택). 3단계 배우기 4개는 미정(결정 23)
- [ ] REL-1 리허설 1 · 보고서 · 발표 자료 · 12/23 리허설 2 · 12/24 제출 zip

## 바로 다음 할 일

0. 흐름 재설계: 결정 23 미정 4개를 사람이 정함 → 로드맵 행·담당 나누기(B UX-10 PR #574 "첫 입장 기능 지도"와 온보딩·랜딩 겹침, 김준섭과 맞추기) → `/spec`. 공채속보 API 조건(고용24 기업회원 전용 여부) 재확인
1. 확인 항목: 면접 질문 생성, 퀴즈 FAILED 이유 문구(`quizFailReason`), #8 흐름 확인 문항(`PREDICT_NEXT`)이 퀴즈·오답 노트에 코드와 함께
2. 팀장 `minjun`으로 시연 저장소 1회 분석 → `DEMO_TEAM_REPOS` → `up -d` (deploy/README 9절 ③-4)
3. 리허설 1: `DEMO_EMAIL=… DEMO_PASSWORD=… node scripts/demo.mjs --demo --base <배포> --api <배포> --url <시연 저장소> --fallback 8 --finale 11` · 06 화면설계서 재촬영(UX-8 AC49)

## 막힌 점 · 주의

- preflight 수정(공통 파일)은 REL-1 PR에 넣고 @JoonseobKim 멘션
- O-1b 브랜치(PR② 기록 미작성) develop보다 187커밋 뒤. PR②는 REL-1과 함께 정리할지 결정 필요
