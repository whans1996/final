# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-06 12:45 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-7-learning-loop

## 현재 기능

**WP-7 학습 루프** (#361) · 브랜치 `feature/WP-7-learning-loop` · spec **APPROVED**(12-06) · 로드맵 12/07~12/08 · Opus/high · 사용자 지시: 머지 전(PR·CI·Codex COMPLETE)까지 진행

## 진행
- ✅ 필수 구현 끝: BE·FE(AC1~5·9~11·14·15·26), AC34~36 시드 R22(d677fc22, 65장, `data/seed/rewrite-r22.json`), 산출물
- ✅ 검증: BE·FE 전체, seed-check `--be` 오류 0, contract-checker 불일치 0, ui-verifier 데스크톱·375px 문제 0 (데모 복습 계획 51·52 넣고 확인 뒤 지움)
- 🟡 다음: push → reviewer → `/pr-review`

## 바로 다음 할 일
1. `git push` (pre-push가 seed 검사까지 돎)
2. reviewer 에이전트(spec·컨벤션·보안) → 지적 반영 커밋
3. `/pr-review`: PR 본문 `Roadmap: WP-7`, `Closes #361`, @JoonseobKim(ErrorCode·V40·R__seed_concepts·메뉴·LicensesView), AC34 사람 표본 10장 이상 요청, MDN·MySQL·Oracle 에이전트의 사실 확인 문장 목록, ③ 판정 낡음 65장(사람이 GMS `seedSource -Pcards=…`)
4. 10단계 완료 표시(로드맵·WBS·간트) → CI 초록·Codex COMPLETE까지 루프 (머지는 사람)

## 막힌 점 / 결정 필요
- spec 9절: 나중 항목(AC6~8·12·13·16~25·27~33·37)을 이 PR에 넣을지 → 12/08 중간 점검

## 주의
- PR 멘션 대상 공통 파일: ErrorCode, V40, R__seed_concepts.sql, App.spec·navItems.spec(메뉴 "오늘 복습"), LicensesView
- 로컬 `vibenote` DB에 V40 적용됨(`local,demo`로 띄움). WP-4 레인은 `vibenote_wp4`라 영향 없음
- BE(:8080 local,demo)·FE(:5173) dev 서버가 이 세션 백그라운드로 떠 있음
