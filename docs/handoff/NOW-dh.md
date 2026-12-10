# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-10 22:52 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-14-demo-mode

## 현재 기능
**WP-14 시연 자동화** — 시작 전, `/spec WP-14` 할 차례 (브랜치 `feature/WP-14-demo-mode`, 로드맵 12/11, 직전 WP-15는 PR #452로 12/10 머지)

## 진행 상태
- [x] WP-15 Spring AI·RAG 챗봇 머지 (PR #452, spec DONE, 이슈 #447 닫힘, Codex ✅ 2616b6f, 4회차 P2 → #453)
- [ ] WP-14 spec 작성·승인 (`docs/specs/WP-14-*.md` 아직 없음)

## 바로 다음 할 일
1. `/spec WP-14`: 읽을 것 `docs/로드맵.md` WP-14 행, `docs/specs/V-3-e2e-coverage-injection.md`(6장면·`--ci` 정의), `scripts/demo.mjs`·`scripts/lib/scenes.mjs`(있으면), 기획서 7.8절. 범위 = `--demo`(headed·PageDown 넘김·영상 녹화), 장면 2 URL 분석과 사전 분석 전환, 마무리 장면
2. spec 승인 뒤 `/implement WP-14` (하네스 `node --test "scripts/test/*.test.mjs"`에 demo 테스트)
3. follow-up #453 (묻기 탭 전송 응답 중복: `frontend/src/components/analysis/CodeQaPanel.vue` `send()`에서 `turns`에 같은 `id`면 붙이지 않기 + Vitest) — 기능 사이 `feature/issue-453-…`

## 막힌 점
- 없음

## 주의
- 로컬 BE :8080은 `local,demo` 프로필로 떠 있음 (로컬 DB에 demo 마이그레이션 적용됨 → `local`만으로는 Flyway 검증 실패)
- `.harness/auth.json` 로그인 상태 만료 → 화면 점검 전 다시 만들기 (데모 계정 상태 `.harness/auth-wp15.json`), 로컬 DB에 점검용 분석 51·대화 2개
- WP-15로 bootJar 45.6MB → 136.3MB, `GMS_CLIENT`(기본 spring-ai, `rest`로 되돌리기) — 배포 VM 업데이트 때 확인
- `docs/점검/2026-12-07-…최종정리.md`는 커밋 안 함
