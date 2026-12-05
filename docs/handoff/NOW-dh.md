# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-05 18:17 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-2-deploy-base

## 현재 기능

**WP-2 배포 기반** (운영 항목 뺌, 기획서 7.8절 35) · 브랜치 `feature/WP-2-deploy-base` · 이슈 #358·#293 · spec `docs/specs/WP-2-deploy-base.md` **APPROVED 12-05**

## 진행
- ✅ `780ced50` AC1·AC3~AC5·AC7~AC24, `74be830d` AC25~AC29 (V37 file_blobs 포함, BE 전체 2,397개 중 실패 8개를 고치고 해당 클래스 재실행 통과), FE 문서 커밋 → push(pre-push 전체 검증) 중
- ⬜ AC2·AC6·AC30 로컬 compose 연습, Schema.sql, contract-checker, /pr-review

## 바로 다음 할 일
1. push 결과 확인 (실패하면 `.harness/logs/verify-*.log` 최신 파일의 실패 클래스부터)
2. 로컬 compose 연습: `deploy/.env` 없음 → 사람이 `deploy/.env.example`을 복사해 SITE_ADDRESS=localhost, LLM_PROVIDER=mock, ALLOW_MOCK_LLM=true, 나머지 무작위 값으로 채움 → `docker compose -f deploy/compose.yml up -d --build` → `ps` healthy → `curl -skI https://localhost/`·`/api/concepts`(헤더 한 번씩)·`/actuator/health` 404·10MB ZIP 업로드 → ui-verifier(https://localhost) → `deploy/backup.sh` → `down -v` → `up -d` → `deploy/restore.sh` → 데이터 복구 확인 → PR 본문 "배포 연습"
3. `node scripts/export-schema.mjs`(Schema.sql), contract-checker → `/pr-review`(새 세션 권장, Closes #358·#293, @JoonseobKim 멘션)

## 막힌 점 / 결정 필요
- 없음. 구현 때 바꾼 것은 spec에 적음 (V36/V37 분할, AiRemainingNote 확장, BusinessException(LLM_503)·LlmBudgetMapper, 수준 전환 감시 30분, 파일 설명도 감시)

## 주의
- Python으로 파일을 쓸 때 `newline=''` 필수 (CRLF면 spotless 실패)
- 공통 파일(SecurityConfig·ProdProfileGuard·application*.yml·ErrorCode·build.gradle·auth·user) 변경 → PR에서 @JoonseobKim 멘션
- 12/06 넘겨주기(A→A·B 배포 프로필·compose·Caddy)는 AC2 로컬 compose 기동 확인 뒤 B에게 알린다
- 📥 EV-2 v2 점수(B→A) 프롬프트 개선 검토: EV-3(12/15~16)에서. GMS 키 12/09 만료
