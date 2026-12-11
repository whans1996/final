# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-11 10:49 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-14-demo-mode

## 현재 기능
**보완 점검 (일정 무관, 브랜치 `feature/WP-14-demo-mode` 위에서 문서만)**: 12/11 4단계(스킬)·5단계(유사 서비스) 보고서 완료, D1~D10 추천안으로 확정, IMP-B01 → #454. **12/11은 점검만** (사용자 결정) → WP-14 시연 자동화는 12/12로 밂 (로드맵·WBS·간트·결정로그·#367 반영).

## 진행 상태
- [x] WP-15 Spring AI·RAG 챗봇 머지 (PR #452, 12/10, follow-up #453)
- [x] 보완 점검 4단계 스킬 탐색 `docs/점검/2026-12-11-보완점검-스킬.md` (D1~D5)
- [x] 보완 점검 5단계 유사 서비스 68개·학습과학 10원칙 `docs/점검/2026-12-11-보완점검-유사서비스.md` (IMP-B01~B14, D6~D10). 원본 `.harness/research/similar/`
- [x] D1~D10 추천안 확정(보고서에 기록), IMP-B01 팀 합계 역산 → #454
- [ ] WP-14 spec 작성·승인 (`docs/specs/WP-14-*.md` 없음)

## 바로 다음 할 일
1. (12/11) 보완 점검 1단계 **G3 분석 결과 설명** 묶음: 새 세션(Opus/high)에 `docs/점검/2026-12-11-보완-점검-프롬프트.md`의 `---` 사이 + "이번 세션은 G3만, 보고서 `docs/점검/2026-12-11-보완점검-G3.md`". 그다음 G5 (G5 때 IMP-B02~B06 "인출 먼저 S 묶음" 함께 확인, B04는 B의 #416 머지 뒤)
2. (12/12) `/spec WP-14`: `docs/로드맵.md` WP-14 행, `docs/specs/V-3-e2e-coverage-injection.md`, `scripts/demo.mjs`(`scripts/lib/scenes.mjs` 없음), 기획서 7.8절. 범위 = `--demo`(headed·PageDown·영상), 장면 2 URL 분석·사전 분석 전환, 마무리 장면
3. follow-up #453 (묻기 탭 응답 중복, `CodeQaPanel.vue` `send()`) · #454 (팀 합계 역산, `TeamStatusService.summary()`)

## 막힌 점
- 없음

## 주의
- 로컬 BE :8080은 `local,demo` 프로필 (로컬 DB에 demo 마이그레이션 적용됨)
- `.harness/auth.json` 만료 → 화면 점검 전 다시 만들기 (`.harness/auth-wp15.json`) · `GMS_CLIENT` 기본 spring-ai, bootJar 136MB → 배포 VM 업데이트 때 확인
- `docs/점검/` 12-07·12-11 문서 4개는 커밋 안 함 · CodeQL·Dependabot 꺼짐 → G11에서 결정 (D5)
