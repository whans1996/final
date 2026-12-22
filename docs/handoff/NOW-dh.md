# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-22 17:05 · 작업자: whans1996 · PC: dh-ssafy · 브랜치: feature/K-4-card-expansion

## 현재 기능

**K-4·TR-1·AS-1 발표 전 밤샘 묶음** · 브랜치 `feature/K-4-card-expansion` · 계획·spec 초안만 있음, 구현 시작 전 · 집 PC에서 시작

## 진행

- [x] 기능 점검·분석 범위·카드 조사, 범위 합의 (12-22 dh-ssafy)
- [x] 실행 계획 `docs/specs/K-4-overnight-plan.md`, spec 초안 `K-4-card-expansion.md`·`TR-1-trust-fixes.md`·`AS-1-analysis-depth.md`, 카드 목록 `K-4-cards.md`, 출처 조건 `K-4-sources.md`
- [ ] PR 1: 카드 보강 20장 + 1차 새 카드 최대 77장 + TR-1 AC1~AC5
- [ ] PR 2: TR-1 AC6·AC7 + AS-1 AC1~AC3 + K-4 AC5
- [ ] 최종 보고서 초안 (REL-1 브랜치, `10-최종보고서.md`는 목차뿐)
- [ ] PR 3: AS-1 AC4~AC6 (JPA → Docker·Actions → Next.js) · 2차 카드 → 일찍 끝나면 3~4차

## 바로 다음 할 일

1. `docs/specs/K-4-overnight-plan.md`를 읽고 2절의 두 가지(spec·출처·구현·PR 승인, 실제 AI 분석 최대 6번·5달러)를 **한 질문으로** 묻는다. 승인받으면 spec 세 개를 `APPROVED`로 바꾸고 다시 묻지 않는다
2. `data/seed/concepts/mybatis/` 15장과 `jpa/` 5장에 `## diagram`·`## practice`·`## interview`를 쓴다 (형식은 `spring/aop.md`), `node scripts/verify.mjs seed`
3. TR-1 AC1부터 실패하는 테스트를 먼저 쓴다 (`CareerReadinessPanel.spec.js:64`)

## 막힌 점 · 주의

- 결정 필요: 위 1번 승인. 머지·재배포는 사람이 한다. 새벽 1시 뒤에는 새 항목을 시작하지 않는다
- 집 PC는 Docker Desktop을 켜야 FE lint가 돈다. 유료 AI는 승인 전에 부르지 않는다
- `feature/O-1c-openai-main-docs`는 다른 세션이 PR 준비 중. 섞지 않는다 (NOW-dh.md 충돌은 나중에 합치는 쪽이 푼다). REL-1·O-1b 사람 작업(재배포·리허설 2)은 그대로 남음
