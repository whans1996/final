# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-10 11:11 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/O-1a-deploy

## 현재 기능
**O-1a 시험 배포** (12/10~12/11, 브랜치 `feature/O-1a-deploy`, spec `docs/specs/O-1a-trial-deploy.md`) — AC1~AC12 승인 12-10, **#448 흡수 AC13~AC15는 다시 승인 대기 (상태 DRAFT)**. 흡수 #340·#391·#446·#443·#327·#448
보류: **WP-15 Spring AI·RAG 챗봇** (12/12~12/13, 브랜치 `feature/WP-15-spring-ai-chat`, 로드맵 반영 커밋만 push됨, spec 없음, 이슈 #447)

## 진행 상태
- [x] 사람 배포 (12-10): `https://waycode-app.duckdns.org` mock LLM 가동, `deploy-1210`=b4f0b699, V58, 운영자 16, 면제 1,16, 참가자 초대 코드 5명·7일(12/17), 백업 cron UTC 19:30·PC 복사 1회
- [x] spec AC1~AC12 승인, 1.1절 실제 값·함정, 결정로그 2행, 로드맵 O-1a 행
- [ ] #448 AC13~AC15 승인 → 상태 APPROVED·커밋 `docs(O-1a): #448 흡수 승인`
- [ ] `/implement O-1a`

## 바로 다음 할 일
1. `/implement O-1a` (Opus/high): ① `scripts/test/deploy.test.mjs`에 `O1a AC1`(application*.yml `${KEY}` ⊂ compose backend env ∪ 넘기지 않는 키 목록)·`O1a AC2` red → `deploy/compose.yml`에 `GEMINI_API_KEY`·`WORK24_RECRUIT_AUTH_KEY`, `.env.example` ② `CodeQuestionSweepTest` AC7·AC8 → `CodeQuestionMapper.xml` 오래된 PENDING FAILED + 사용 기록 삭제, `AnalysisRecovery.recover()`·`StuckJobWatchdog.sweep()` ③ AC9 `findFiles` 상한 `qa.candidate-files`=200 ④ AC10 `NcsSyncService.fetchKept()` 전체 마감 `ncs.total-timeout`=100s ⑤ AC13~15 `views/admin/AdminSignupInvitesView.vue`·`api/adminSignupInvites.js`·`router/routes/admin.js`(order 50) Vitest 먼저 ⑥ README(develop·IAP·포트 먼저 순서·cron UTC·함정·남은 일)·기획서 7.8절 28 비고·점검 1.8절
2. 새 태그로 VM 업데이트 → AC11 사람 확인 기록

## 막힌 점
없음 (GMS 키 대기: AC4·AC12만 영향)

## 주의
- 남은 사람 일: GMS 키 뒤 mock 해제·샘플 분석, 발표 전 DEMO_PASSWORD 교체·노출된 초대 코드 취소·토큰 만료 확인, 전날 백업 복사·복구 연습, 12월 비용 약 2만 원 원인 확인
- 초대 코드 원문은 저장소·이슈·PR에 쓰지 않는다
- PR에서 @JoonseobKim 멘션 (관리자 라우트 공통). `docs/결정로그.md` 끝 행이 WP-15 브랜치와 겹쳐 충돌 가능 (모두 남기면 됨)
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다 (미추적)
