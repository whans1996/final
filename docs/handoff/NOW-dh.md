# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-10 15:05 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/O-1a-deploy

## 현재 기능
**O-1a 시험 배포** (12/10~12/11, `feature/O-1a-deploy`, spec `docs/specs/O-1a-trial-deploy.md`) — **`/pr-review` 진행 중 (PR 아직 안 열림)**. 흡수 #391·#446·#443·#448·#449 Closes, #340·#327 Refs
보류: **WP-15 Spring AI·RAG 챗봇** (12/12~12/13, `feature/WP-15-spring-ai-chat`, spec 없음, #447)

## 진행 상태
- [x] 사람 배포 12-10, AC1~AC3·AC6·AC7~AC10·AC13~AC15 구현·커밋 (head 40852e5)
- [x] /pr-review 2단계: contract-checker 불일치 0, reviewer 반드시 수정 1·권장 7 → 사용자 "모두 반영"
- [ ] **커밋 안 된 수정** (아래 파일): NCS 마감 보강·권장 7건. 하네스 27개·FE 13개·`NcsSyncServiceTest` 4개 통과, spotlessApply 끝, **모두 stage됨**. 커밋 hook 재시도가 **메모리 부족으로 강제 종료**(verify all·dev 서버도) → 커밋 안 됨
  - `NcsSyncService.fetchKept()` 쪽 받기 전 남은 시간 < 연결+읽기면 NCS_002, 받은 뒤 마감 넘으면 마지막 쪽도 저장 안 함. `NcsSyncServiceTest` AC10 새 테스트 2개, 기존 테스트 기대값 3→2쪽
  - 권장: Javadoc 2곳·README 142줄·yml `qa.candidate-files`·`done()` 주석·FE `errorCode(e)==='INVITE_404'`·새 `api/__tests__/adminSignupInvites.spec.js`·`deploy.test.mjs` `O1a AC10 …`·spec GCP ID 가림
- [x] PR 설명 `.harness/pr-O-1a.md` (Roadmap 검사 통과)

## 바로 다음 할 일
1. `node scripts/verify.mjs be` (또는 `cd backend && ./gradlew test --tests "*NcsSyncServiceTest*"` 먼저) 통과 확인
2. 커밋 `fix(O-1a): NCS 마감을 쪽 받기 전·마지막 쪽에도 확인, 리뷰 권장 반영` → `git push` (pre-push 전체 검증, timeout 600000)
3. 사용자 확인 뒤 `gh pr create --base develop --title "feat(O-1a): 시험 배포 — 배포 설정 빈틈·멈춘 코드 질문 정리·NCS 마감·관리자 가입 초대 화면" --body-file .harness/pr-O-1a.md` → `gh pr checks` → `node scripts/codex-review.mjs <PR> --request --wait --status` (백그라운드)
4. 머지 뒤 `deploy-1211` 태그로 VM 업데이트, AC5·AC11 사람 확인을 PR "시험 배포 기록"에 덧붙임, 김준섭에게 초대 코드 전달

## 막힌 점
없음 (GMS 키 대기: AC4·AC12만 영향)

## 주의
- 초대 코드 원문·계정 비밀번호·GCP 프로젝트 ID는 저장소·이슈·PR에 쓰지 않는다. `docs/점검/2026-12-07-…최종정리.md`는 커밋 안 함. 로컬 BE는 `ADMIN_BOOTSTRAP_EMAIL` 환경변수로만
