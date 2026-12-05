# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-05 18:53 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-2-deploy-base

## 현재 기능

**WP-2 배포 기반** (운영 항목 뺌, 기획서 7.8절 35) · 브랜치 `feature/WP-2-deploy-base` · 이슈 #358·#293 · spec `docs/specs/WP-2-deploy-base.md` **APPROVED 12-05**

## 진행
- ✅ 커밋·push: `780ced50` AC1~AC24, `74be830d` AC25~AC29, `e687a1fb` 연습 수정(/actuator*·MSYS_NO_PATHCONV), `887be232` Schema.sql(V37)
- ✅ 로컬 compose 연습 12-05 (PR 본문 "배포 연습"에 옮길 것): `up -d --build` 3개 healthy, 열린 포트 80·443만 / `/`·`/api/concepts` 보안 헤더 한 번씩(CSP·XFO·nosniff·Referrer·HSTS) / http→https 308 / `/actuator`·`/actuator/health`·`/actuator/env` 404 / SPA 깊은 경로 200 / 9.5MB ZIP 202 → mock DONE, 11MB 413 `COMMON_413` / 공개 데모 비밀번호 401(DEMO_PASSWORD 재설정 로그) / 로그인 11번째 429+Retry-After / 파일 3·blob 3 / backup.sh → down -v → up → restore.sh → 회원·분석 DONE·파일 3 복구
- ✅ ui-verifier https://localhost: CSP 위반 0, 랜딩·로그인·홈·분석 상세(파일 코드)·구조·개념·다크·새로고침 정상 (구조 그래프가 노드 2개일 때 크게 확대·미니맵 겹침은 vue-flow fitView, 배포 무관) / contract-checker 불일치 0 (LevelSwitcher 멈춤 문구 `61de3fb3`로 고침)

## 바로 다음 할 일
1. `docker compose -f deploy/compose.yml down -v`로 연습 정리 (deploy/.env는 연습용 값, gitignore)
2. B에게 12/06 넘겨주기 알림 (compose 기동 확인됨) → `/clear` 뒤 `/pr-review` (Closes #358·#293, @JoonseobKim 멘션, PR 본문 "배포 연습" = 위 기록)

## 막힌 점 / 결정 필요
- 없음. 구현 때 바꾼 것은 spec에 적음 (V36/V37 분할, AiRemainingNote 확장, BusinessException(LLM_503)·LlmBudgetMapper, 수준 전환 감시 30분, 파일 설명도 감시)

## 주의
- Python으로 파일을 쓸 때 `newline=''` 필수 (CRLF면 spotless 실패)
- 공통 파일(SecurityConfig·ProdProfileGuard·application*.yml·ErrorCode·build.gradle·auth·user) 변경 → PR에서 @JoonseobKim 멘션
- 12/06 넘겨주기(A→A·B 배포 프로필·compose·Caddy)는 AC2 로컬 compose 기동 확인 뒤 B에게 알린다
- 📥 EV-2 v2 점수(B→A) 프롬프트 개선 검토: EV-3(12/15~16)에서. GMS 키 12/09 만료
