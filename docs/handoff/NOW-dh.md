# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-05 18:14 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-2-deploy-base

## 현재 기능

**WP-2 배포 기반** (운영 항목 뺌, 기획서 7.8절 35) · 브랜치 `feature/WP-2-deploy-base` · 이슈 #358·#293 · spec `docs/specs/WP-2-deploy-base.md` **APPROVED 12-05**

## 진행
- ✅ push됨 `780ced50` AC1·AC3~AC5·AC7~AC24 (pre-push 전체 검증 통과)
- 🔨 미커밋: AC25·AC26 `analysis/StuckJobWatchdog`·`StuckJobProperties`(재시작 복구 SQL에 선택 `before` 조건), AC27 `analysis/QuickExecutorConfig`(피드백·퀴즈 재생성 Launcher 이전), AC28·AC29 `V37__file_blobs.sql`·`insertBlobs`·`deleteOrphanBlobs`·매퍼 JOIN·테스트 31개 파일 `TestBlobs.put` 변환, 문서(spec·ERD·demo README·CLAUDE.md·환경설정)
- AC25~27 대상 테스트 382개 통과. BE 전체(`node scripts/verify.mjs be`)는 V37 포함 실행 중 (결과 미확인)

## 바로 다음 할 일
1. BE 전체 결과 확인. 실패 시 V37 관련이면 해당 테스트의 `INSERT INTO analysis_files`(content_hash + `SHA2(?, 256)` + `TestBlobs.put`)나 원문 SELECT의 `JOIN file_blobs` 확인. 새 테스트 `FileBlobMapperTest`·`StuckJobWatchdogTest`·`QuickExecutorConfigTest`
2. green이면 커밋 2개(`feat(WP-2): AC25~AC27 …`, `feat(WP-2): AC28·AC29 file_blobs …`) → push. CODEOWNERS 확인(`node scripts/owners.mjs` 새 파일)
3. 로컬 compose 연습: `deploy/.env` 없음(연습용 값 생성 여부 사용자와 정함) → `docker compose -f deploy/compose.yml up -d --build` → ui-verifier(https://localhost)·헤더 curl·10MB ZIP·actuator 404 → backup.sh → down -v → up → restore.sh → PR 본문 "배포 연습"
4. `node scripts/export-schema.mjs`(Schema.sql), contract-checker → `/pr-review`(새 세션 권장)

## 막힌 점 / 결정 필요
- 없음. 구현 때 바꾼 것은 spec에 적음 (V36/V37 분할, AiRemainingNote 확장, BusinessException(LLM_503)·LlmBudgetMapper, 수준 전환 감시 30분, 파일 설명도 감시)

## 주의
- Python으로 파일을 쓸 때 `newline=''` 필수 (CRLF면 spotless 실패)
- 공통 파일(SecurityConfig·ProdProfileGuard·application*.yml·ErrorCode·build.gradle·auth·user) 변경 → PR에서 @JoonseobKim 멘션
- 12/06 넘겨주기(A→A·B 배포 프로필·compose·Caddy)는 AC2 로컬 compose 기동 확인 뒤 B에게 알린다
- 📥 EV-2 v2 점수(B→A) 프롬프트 개선 검토: EV-3(12/15~16)에서. GMS 키 12/09 만료
