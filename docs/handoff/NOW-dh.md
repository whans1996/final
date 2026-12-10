# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-10 13:45 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/O-1a-deploy

## 현재 기능
**O-1a 시험 배포** (12/10~12/11, `feature/O-1a-deploy`, spec `docs/specs/O-1a-trial-deploy.md`) — **구현 끝, `/pr-review` 차례**. 흡수 #340·#391·#446·#443·#327·#448
보류: **WP-15 Spring AI·RAG 챗봇** (12/12~12/13, `feature/WP-15-spring-ai-chat`, spec 없음, #447)

## 진행 상태
- [x] 사람 배포 12-10 (`waycode-app.duckdns.org`, mock, `deploy-1210`). AC1·AC2 커밋 4f6c991
- [x] AC13~15 커밋 f4689a3 (`AdminSignupInvitesView.vue`·`api/adminSignupInvites.js`·`routes/admin.js` order 50, Vitest 10개, 화면 설계서 SC-42)
- [x] AC3·AC6 커밋 6293b51, AC7~AC10 BE 커밋 5c7e5eb (BE 전체 통과·줄 커버리지 95.9%), CODEOWNERS 15a9dfb
- [x] ui-verifier: 로컬 ADMIN 세션(`.harness/auth-admin.json`, gitignore)으로 `/admin/signup-invites` 데스크톱·모바일 통과, SC-42 스크린샷 2장 커밋. 모바일 관리자 메뉴 현재 탭이 화면 밖 → `AdminLayout.vue` 여러 줄 감기로 고침(#449, 공통 → @JoonseobKim)

## 바로 다음 할 일
1. `/pr-review` — PR 본문 "시험 배포 기록"(12-10 사람 배포), `Closes #340 #391 #446 #443 #327 #448 #449`, `Roadmap: O-1a`, @JoonseobKim 멘션(공통: `routes/admin.js`·`views/admin/*`·`api/adminSignupInvites.js`·`NcsSyncService`·`NcsProperties`·`tailwindMigration.spec.js`·CODEOWNERS·`layouts/AdminLayout.vue`), 스크린샷 `node scripts/pr-screens.mjs SC-42`
2. 머지 뒤 새 태그 `deploy-1211`로 VM 업데이트 → 사람이 AC5·AC11 확인, 김준섭에게 초대 코드 전달(12/11)

## 막힌 점
없음 (GMS 키 대기: AC4·AC12만 영향)

## 주의
- 로컬 BE는 `ADMIN_BOOTSTRAP_EMAIL` 환경변수로만 띄움(.env 미수정). 로컬 운영자 계정은 로컬 DB에만 가입
- 초대 코드 원문·계정 비밀번호는 저장소·이슈·PR에 쓰지 않는다. `docs/점검/2026-12-07-…최종정리.md`는 커밋 안 함
