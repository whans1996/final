# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-10 11:15 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/O-1a-deploy

## 현재 기능
**O-1a 시험 배포** (12/10~12/11, 브랜치 `feature/O-1a-deploy`, spec `docs/specs/O-1a-trial-deploy.md`) — **`/implement` 진행 중** (AC1~AC15). 흡수 #340·#391·#446·#443·#327·#448
보류: **WP-15 Spring AI·RAG 챗봇** (12/12~12/13, 브랜치 `feature/WP-15-spring-ai-chat`, 로드맵 반영 커밋만 push됨, spec 없음, 이슈 #447)

## 진행 상태
- [x] 사람 배포 (12-10): `https://waycode-app.duckdns.org` mock LLM 가동, `deploy-1210`=b4f0b699, V58, 운영자 16, 면제 1,16, 참가자 초대 코드 5명·7일(12/17), 백업 cron UTC 19:30
- [x] spec AC1~AC15 승인
- [x] AC1·AC2: `deploy.test.mjs` `O1a AC1`(설정 `${KEY}` ⊂ compose ∪ `NOT_PASSED_TO_BACKEND`)·`O1a AC2`, compose·`.env.example`에 `GEMINI_API_KEY`
- [ ] AC7·AC8 (#446) → AC9 (#443) → AC10 (#327) → AC13~15 (#448 FE) → AC3·AC6 문서

## 바로 다음 할 일
1. AC7·AC8: `backend/src/test/.../CodeQuestionSweepTest` (`AC7_10분_넘은_PENDING은_FAILED와_사용기록_삭제`·`AC7_최근_PENDING은_그대로`·`AC8_정리_뒤_늦은_complete는_0행`) red → `CodeQuestionMapper.xml` 오래된 PENDING FAILED + 사용 기록 삭제, `AnalysisRecovery.recover()`·`StuckJobWatchdog.sweep()`에서 호출
2. AC9 `findFiles` 상한 `qa.candidate-files`=200, AC10 `NcsSyncService` 전체 마감 `ncs.total-timeout`=100s
3. AC13~15 `views/admin/AdminSignupInvitesView.vue`·`api/adminSignupInvites.js`·`router/routes/admin.js`(order 50) Vitest 먼저
4. README(develop·IAP·포트 먼저 순서·cron UTC·함정·남은 일)·결정로그·기획서 7.8절 28 비고·점검 1.8절 → 새 태그로 VM 업데이트 → AC11 사람 확인

## 막힌 점
없음 (GMS 키 대기: AC4·AC12만 영향)

## 주의
- 남은 사람 일: GMS 키 뒤 mock 해제·샘플 분석, 발표 전 DEMO_PASSWORD 교체·노출된 초대 코드 취소·토큰 만료 확인, 전날 백업 복사·복구 연습, 12월 비용 약 2만 원 원인 확인
- 초대 코드 원문은 저장소·이슈·PR에 쓰지 않는다
- PR에서 @JoonseobKim 멘션 (관리자 라우트 공통). `docs/결정로그.md` 끝 행이 WP-15 브랜치와 겹쳐 충돌 가능 (모두 남기면 됨)
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다 (미추적)
