# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-05 17:29 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-2-deploy-base

## 현재 기능

**WP-2 배포 기반** (운영 항목 뺌, 기획서 7.8절 35) · 브랜치 `feature/WP-2-deploy-base` · 이슈 #358·#293 · spec `docs/specs/WP-2-deploy-base.md` **APPROVED 12-05**
직전: WP-6 PR② #381 머지 12/05 14:35 KST

## 진행
- ✅ /pickup, WP-2 브랜치, spec 초안·결정 6개·로드맵·WBS
- ✅ spec 승인 (김동환 12-05)
- 🔨 /implement WP-2 시작: 이번 세션 목표 V36 + AC9·AC12(ProdProfileGuardTest) → AC13·AC14 → AC15·AC16

## 바로 다음 할 일
1. `backend/src/main/resources/db/migration/V36__deploy_base.sql`(file_blobs·retry_count 3개, spec 4절)
2. `ProdProfileGuardTest`에 AC9(DB_PASSWORD·GITHUB_TOKEN·mock+allow-mock-llm·gms 키·ADMIN_BOOTSTRAP_EMAIL·AI_LIMITS_EXEMPT_EMAILS)·AC12(DEMO_PASSWORD) red → `ProdProfileGuard` green
3. 이후 AC13 `DemoAccountGuardTest`, AC14 `UserWithdrawalDemoTest`, AC15 `AdminBootstrapTest`, AC16 `AiUsageServiceTest`

## 막힌 점 / 결정 필요
- 없음 (30개 AC라 12/07까지 갈 수 있음. 늦으면 완료 표시 커밋에서 로드맵 끝 날짜·넘겨주는 시점 수정)

## 주의
- 공통 파일(SecurityConfig·ProdProfileGuard·application*.yml·ErrorCode·build.gradle·auth/user) 변경 → PR에서 @JoonseobKim 멘션
- 12/06 넘겨주기(A→A·B 배포 프로필·compose·Caddy)는 AC2 로컬 compose 기동 확인 뒤 B에게 알린다 (spec 1.2절)
- 📥 EV-2 v2 점수(B→A) 프롬프트 개선 검토: EV-3(12/15~16)에서. GMS 키 12/09 만료
- 레인 wp4(WP-4)는 NOW·포트 미등록 → 그 폴더 세션에서 `node scripts/lane.mjs init`
