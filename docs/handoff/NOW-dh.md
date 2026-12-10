# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-10 12:17 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/O-1a-deploy

## 현재 기능
**O-1a 시험 배포** (12/10~12/11, `feature/O-1a-deploy`, spec `docs/specs/O-1a-trial-deploy.md`) — **`/implement` 진행 중**. 흡수 #340·#391·#446·#443·#327·#448
보류: **WP-15 Spring AI·RAG 챗봇** (12/12~12/13, `feature/WP-15-spring-ai-chat`, spec 없음, #447)

## 진행 상태
- [x] 사람 배포 12-10 (`waycode-app.duckdns.org`, mock, `deploy-1210`). AC1·AC2 커밋 4f6c991
- [x] AC13~15 커밋 f4689a3 (`AdminSignupInvitesView.vue`·`api/adminSignupInvites.js`·`routes/admin.js` order 50, Vitest 10개, 화면 설계서 SC-42). FE 전체 검증 통과(`tailwindMigration.spec.js` 181개로 고침)
- [x] AC3·AC6 커밋 6293b51 (README 3-1·3-2·7·8절, 기획서 7.8절 28, 점검 1.8절, `backup.sh` cron 주석)
- [x] AC7~AC10 BE 커밋 (`CodeQuestionSweepTest` 6·`CodeQuestionMapperTest` AC9·`NcsSyncServiceTest` 2, BE 전체 통과·줄 커버리지 95.9%)
- [x] push 15a9dfb (CODEOWNERS에 `api/adminSignupInvites.*` 공통 추가)
- [ ] ui-verifier: 가드(USER → /dashboard)만 확인. 로컬 ADMIN 세션이 없어 본 화면 미점검 → 사용자에게 방법 물음

## 바로 다음 할 일
1. ADMIN 세션 `.harness/auth-admin.json`이 생기면 `node scripts/ui-check.mjs /admin/signup-invites --storage .harness/auth-admin.json --mobile` → SC-42 스크린샷 (또는 배포 서버에서 사람 확인) → `/pr-review` (PR 본문 "시험 배포 기록", `Closes #340 #391 #446 #443 #327 #448`, @JoonseobKim)

## 막힌 점
없음 (GMS 키 대기: AC4·AC12만 영향)

## 주의
- 공통 파일 변경: `routes/admin.js`, `views/admin/*`, `NcsSyncService`·`NcsProperties`, `tailwindMigration.spec.js` → PR에서 @JoonseobKim 멘션
- spec AC7 문구 명확히 함: 기동 복구는 시각과 관계없이 모두 FAILED (사용자에게 보고함)
- 초대 코드 원문은 저장소·이슈·PR에 쓰지 않는다. `docs/점검/2026-12-07-…최종정리.md`는 커밋 안 함
