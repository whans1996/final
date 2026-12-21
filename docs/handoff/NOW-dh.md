# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-22 02:02 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/FR-1d-learn-room

## 현재 기능

**FR-1d 배우기 방** (12/21~12/23, A) · 브랜치 `feature/FR-1d-learn-room` · 지금 단계: **PR #592 Codex ✅ edcb896 (재리뷰 3회, P1 4건·P2 1건 반영), 완료 표시 커밋(로드맵·WBS·간트 12/22). CI 확인 뒤 사람이 머지 — #584(FR-1a) 먼저 머지하고 이 브랜치에 develop 병합 필요**
정본: spec `docs/specs/FR-1-flow-redesign.md` 2.4절·3·4절·10절, 모양 `docs/specs/FR-1-ui.md` 4.8·5절. FR-1a PR #584는 CI 초록·Codex ✅ → 사람 머지 대기

## 진행

- [x] FR-1c 예약 커밋 cherry-pick (45eca3bb)
- [x] AC43 모션 끄기 (4fef03f9), AC42·44·45 (5be0c135), AC41·48·51 (31cfed5f), AC49 테스트
- [x] AC46 FE (b6d0edad·e73c778c·3ad99e77): `CustomUnitPicker`, `createCustomFlowUnit`, `/learn/:unitId` PENDING 2초 폴링
- [x] AC46~48 BE (754fc870): `POST /flow-units/custom`, V78 `source`·`status`·`created_by`, `ANALYSIS_038`, `FlowUnitCustomControllerTest` 7·`CustomUnitParserTest` 5, verify be 통과
- [x] 문서: 화면설계서 SC-07·19, spec 10절, ERD, conventions, CODEOWNERS `quizGrounding`
- [x] PR 본문 초안 `.harness/pr-FR-1d.md` (Roadmap: FR-1d, @JoonseobKim, "FR-1a 머지 뒤 develop 병합 필요")
- [나중] AC50 시드 카드 애니메이션, AC52 작은 지도 겹치기

- [x] reviewer 반드시 수정 (FE e39e77b0, BE 리뷰 커밋·V79): ①②④ 근거 없는 AI 문항 → BE가 저장 때 `hidden_at`(V79 + 저장 경로, 전부 없으면 예외), FE `AnalysisQuizTab`·`QuizView` 거르기 제거(e39e77b0), ③ 만드는 중 분석 삭제 → `completeCustom` 0행·PENDING→FAILED (BE 서브에이전트)
- [x] reviewer 권장 FE(e39e77b0): `?motion=off` → `syncMotionClass`(useReducedMotion watch), `CustomUnitPicker` 선별 밖 파일 이름·OFF 분석 숨김, AC45 확인 단계 `check-facts`·첨삭 피드백 AI 표시

## 바로 다음 할 일

1. 사람: PR #584(FR-1a) 머지 → 이 브랜치 `git merge origin/develop` → push → CI 초록 확인 → PR #592 머지 (Codex 재리뷰는 FR-1a 파일만 바뀌면 필요 없음, 바뀌면 `node scripts/codex-review.mjs 592 --request --wait --status`)
2. 다음 A 항목: `node scripts/roadmap.mjs --next --after FR-1d`

## 막힌 점 · 주의

- 공통 파일(`useReducedMotion.js`·`main.css`·`ErrorCode`·V78·`FlowSequence`(B)·설정 절) → PR @JoonseobKim
- 후속: #580 MapRoom `markMapSeen()`(FR-1g 뒤), #591 AC50·AC52 [나중]
- 스크린샷: 로컬 공유 DB의 다른 브랜치 Flyway로 BE가 안 뜸
- AC47 테스트는 KST 자정 무렵 실행하면 흔들릴 수 있음 (서브에이전트 보고)
