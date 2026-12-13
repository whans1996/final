# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-13 14:22 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-14-demo-mode

## 현재 기능
**WP-14 시연 자동화** (`feature/WP-14-demo-mode`, 12-13 develop 합침 a056848). spec `docs/specs/WP-14-demo-mode.md` APPROVED(12-13), /implement 진행. 결정 3개(인자+환경변수, 장면 5 기록·장면 6 같은 계정, 배지 확인은 ST-1)는 spec 1.1절·결정로그 12-13.

## 진행 상태
- [x] follow-up 다섯 묶음 머지(12-12), develop 합침(WBS 충돌 해결, 12-13)
- [x] WP-14 spec 초안 (AC1~AC12)
- [ ] spec 승인 → `/implement WP-14`

## 바로 다음 할 일
1. spec 승인 받으면 상태 APPROVED·승인 칸 → `docs(WP-14): spec 승인` 커밋·push
2. `/implement WP-14`: `scripts/test/demo.test.mjs`에 AC1~AC5 실패 테스트(parseDemoArgs 새 인자, demoAccount(env), scenesFor('ci'|'demo'), createAdvanceGate) → `scripts/lib/demo/args.mjs`·`scenes.mjs`·새 `gate.mjs`·`scripts/demo.mjs`
3. 로컬 확인: BE `local,demo`(DB vibenote_e2e) + FE dev, `DEMO_EMAIL=sprout@example.com DEMO_PASSWORD=<data/demo/README.md 공개값> node scripts/demo.mjs --demo --auto --record --url <작은 공개 저장소> --fallback <ZIP 분석 ID> --wait 10`, 그리고 `--ci` 회귀
4. 남은 후속: #480 CI Gradle 캐시, #458 흐름 한도(O-1b 전), #467 관리 패널 접기

## 막힌 점
- 없음

## 주의
- 하네스 전체 검증에서 session-start 15초 테스트가 부하 때 21초로 실패(단독 13초 통과) → 불안정 가능
- 로컬 DB는 demo 마이그레이션이 들어 있어 BE는 `--spring.profiles.active=local,demo`로 띄운다
- 마무리 장면 단계 배지(AC10)는 mock에서 실패가 정상, 실제 확인은 ST-1
- PC 메모리: push 전체 검증 중 다른 큰 작업 금지
