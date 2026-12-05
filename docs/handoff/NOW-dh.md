# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-05 17:50 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-2-deploy-base

## 현재 기능

**WP-2 배포 기반** (운영 항목 뺌, 기획서 7.8절 35) · 브랜치 `feature/WP-2-deploy-base` · 이슈 #358·#293 · spec `docs/specs/WP-2-deploy-base.md` **APPROVED 12-05**

## 진행
- ✅ spec 승인, AC1·AC3~AC5·AC7~AC24 구현·테스트 (BE 대상 278개·FE 236개·deploy.test 11개 통과, 그 전 전체 BE 2,384개 중 실패는 고친 4개뿐)
- ✅ 배포 파일: `backend/Dockerfile`·`frontend/Dockerfile`(추가 빌드 맥락 deploy·data)·`deploy/compose.yml`·`Caddyfile`·`.env.example`·`README.md`·`admin.sh`·`backup.sh`·`restore.sh`·`.github/workflows/images.yml`
- ⬜ AC25~AC29 (N3 감시·N5 quickExecutor·N8 file_blobs V37), AC2·AC6·AC30 로컬 compose 연습

## 바로 다음 할 일
1. AC25·AC26 `StuckJobWatchdog`(새, `jobs.stuck.cron` 기본 `0 */5 * * * *`, `-`면 끔 → IntegrationTestBase에 `jobs.stuck.cron=-`): `AnalysisMapper.markFailed`는 이미 `status NOT IN ('DONE','FAILED')` 조건, 흐름 `complete`는 `status='PENDING'` 조건 → `StuckJobWatchdogTest`·`AnalysisPipelineLateWriteTest`
2. AC27 `quickExecutor`(core 2·max 2·queue 20): 면접 답 피드백(`InterviewFeedbackLauncher`)·퀴즈 재생성이 쓰게 → `QuickExecutorConfigTest`
3. AC28·AC29 `V37__file_blobs.sql` + `analysis_files.content` 읽는 매퍼 전부를 `file_blobs` JOIN으로, 분석 soft delete 때 고아 blob 삭제 → `FileBlobMapperTest`
4. 로컬 compose 연습: `deploy/.env`(SITE_ADDRESS=localhost, LLM_PROVIDER=mock, ALLOW_MOCK_LLM=true) → `docker compose -f deploy/compose.yml up -d --build` → ui-verifier(https://localhost) → 백업·복구 → PR 본문 기록

## 막힌 점 / 결정 필요
- 없음. 구현 중 바꾼 것은 spec 4·5·6절에 적음 (V36/V37 분할, AiRemainingNote 확장, 가드는 BusinessException(LLM_503)·LlmBudgetMapper)

## 주의
- Python으로 파일을 쓸 때 `newline=''` 필수 (Windows에서 CRLF로 바뀌어 spotless가 깨짐, 12-05 한 번 발생)
- 공통 파일(SecurityConfig·ProdProfileGuard·application*.yml·ErrorCode·build.gradle·auth·user) 변경 → PR에서 @JoonseobKim 멘션
- 12/06 넘겨주기(A→A·B 배포 프로필·compose·Caddy)는 AC2 로컬 compose 기동 확인 뒤 B에게 알린다 (spec 1.2절)
- 📥 EV-2 v2 점수(B→A) 프롬프트 개선 검토: EV-3(12/15~16)에서. GMS 키 12/09 만료
