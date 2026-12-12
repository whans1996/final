# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-12 22:27 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-14-demo-mode

## 현재 기능
**WP-14 시연 자동화** (`feature/WP-14-demo-mode`, 12-12 develop 합침 e0458b5). 남은 follow-up 다섯 묶음(PR #475~#479)은 12/12 모두 머지, Closes 이슈 22개 닫힘 확인. WP-14는 12/13으로 하루 밂(결정로그 12-12 끝 행).

## 진행 상태
- [x] 분석·학습 전수 점검, D12~D15·D18~D23 결정, 0단계 이슈 처리(#460~#468 등은 다섯 묶음으로 머지)
- [x] PR #475~#479 머지(12-12), 로드맵 WP-14 12/13·ST-1 follow-up 묶음 완료 반영, WBS·간트 동일
- [ ] WP-14 spec 작성·승인 (`docs/specs/WP-14-*.md` 없음)

## 바로 다음 할 일
1. (새 세션 Opus/high) `/spec WP-14`: 근거는 `docs/로드맵.md` WP-14 행, `docs/specs/V-3-e2e-coverage-injection.md`, `scripts/demo.mjs`·`scripts/lib/demo/scenes.mjs`. 범위 = `--demo`(headed·PageDown·영상)·장면 2 URL 분석과 사전 분석 전환·마무리 장면 + WP-5 AC14 단계 배지 E2E(G3 19)
2. 이 브랜치 FE node_modules를 develop lock에 맞춘다(`cd frontend && npm ci`, mermaid 빠짐)
3. 남은 후속: #480 CI Gradle 캐시(429), #458 흐름 한도(O-1b 전), #467 관리 패널 접기(동결 전후)
4. 나중(사람 요청 시): persistence-context 카드 GMS 재판정 `LLM_PROVIDER=gms ./gradlew seedSource -Pcard=jpa/persistence-context` (prompt-evaluator)

## 막힌 점
- 없음

## 주의
- 로컬 DB는 demo 마이그레이션이 들어 있어 BE는 `--spring.profiles.active=local,demo`로 띄운다
- 테스트에서 concepts를 넣을 때 source 'SEED'는 쓰지 않는다(시드 검사 테스트와 DB 공유)
- PC 메모리: push 전체 검증 중 다른 큰 작업 금지
- 전수 점검의 실제 LLM 품질(식별자 환각 등)은 미확인 → 사람 요청 시 prompt-evaluator
