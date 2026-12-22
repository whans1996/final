# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-22 18:57 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/DM-1-auto-demo

## 현재 기능

**DM-1 자동 시연 실행기** · 브랜치 `feature/DM-1-auto-demo`(develop에서) · @dh-home · spec `docs/specs/DM-1-auto-demo.md` APPROVED · PR 1 #619(K-4·TR-1) Codex·CI 대기

## 진행

- [x] PR 1 #619 생성 (K-4 카드 350장·AC5 목록 상한, TR-1 AC1~AC5, DM-1 문서), #618에 보존 목록 링크
- [x] DM-1: `scripts/lib/demo/human.mjs`(커서·한 자씩·메뉴 이동·머무름), `plan.mjs`(참고 6장면 240초·timing), `gate.mjs` createControls·bindControls, `args.mjs --human`, `runner.mjs` Esc 중지, `demo.mjs`, `scripts/demo-launch.cmd`, 테스트 `demo-human.test.mjs` 10개 + demo.test.mjs 통과(29)
- [ ] 로컬 실제 1회 실행(QA-1과 함께) → PR, 김준섭 장면 계획(12/23 정오) 받으면 plan.mjs HUMAN_PLAN 교체

## 바로 다음 할 일

1. DM-1 커밋·push(`git push -u origin feature/DM-1-auto-demo`)·PR(Roadmap: DM-1)
2. QA-1: BE `DB_URL=…vibenote_e2e… AUTH_SIGNUP_LIMIT=100 ./gradlew bootRun --args='--spring.profiles.active=local,demo'`, FE `npm run dev`, `node scripts/demo.mjs --ci`, 그다음 `DEMO_EMAIL=sprout@example.com DEMO_PASSWORD=… node scripts/demo.mjs --demo --auto --human --url <dev 공개 저장소> --fallback <sprout DONE 분석 ID> --record` → timing.json·⚠️ 메뉴 대체 확인
3. #619 Codex 결과(scratchpad/codex-619.log) 반영
4. PR 2 `feature/TR-1-trust-fixes`: TR-1 AC6·AC7, AS-1 AC1~AC3

## 막힌 점 · 주의

- `scratchpad/doc1` worktree 삭제는 가드가 막음 → 사용자에게 PowerShell 명령 안내함
- 머지·재배포·GitLab push는 사람. DM-1은 앱 코드 안 바꿈
