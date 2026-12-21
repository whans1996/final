# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-22 00:27 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/FR-1d-learn-room

## 현재 기능

**FR-1d 배우기 방** (12/21~12/23, A) · 브랜치 `feature/FR-1d-learn-room` · 지금 단계: **AC41~AC49·AC51 구현 끝(BE 754fc870, FE e73c778c·3ad99e77), develop 병합(d1cb0a24), /pr-review 2단계(verifier·reviewer 결과 대기, contract-checker 불일치 0)**
정본: spec `docs/specs/FR-1-flow-redesign.md` 2.4절·3·4절·10절, 모양 `docs/specs/FR-1-ui.md` 4.8·5절. FR-1a PR #584는 CI 초록·Codex ✅ → 사람 머지 대기

## 진행

- [x] FR-1c 예약 커밋 cherry-pick (45eca3bb)
- [x] AC43 모션 끄기 (4fef03f9), AC42·44·45 (5be0c135), AC41·48·51 (31cfed5f), AC49 테스트
- [x] AC46 FE (b6d0edad·e73c778c·3ad99e77): `CustomUnitPicker`, `createCustomFlowUnit`, `/learn/:unitId` PENDING 2초 폴링
- [x] AC46~48 BE (754fc870): `POST /flow-units/custom`, V78 `source`·`status`·`created_by`, `ANALYSIS_038`, `FlowUnitCustomControllerTest` 7·`CustomUnitParserTest` 5, verify be 통과
- [x] 문서: 화면설계서 SC-07·19, spec 10절, ERD, conventions, CODEOWNERS `quizGrounding`
- [x] PR 본문 초안 `.harness/pr-FR-1d.md` (Roadmap: FR-1d, @JoonseobKim, "FR-1a 머지 뒤 develop 병합 필요")
- [나중] AC50 시드 카드 애니메이션, AC52 작은 지도 겹치기

## 바로 다음 할 일

1. verifier(`verify.mjs all`)·reviewer 결과 → 반드시 수정은 실패 테스트부터 `fix(FR-1d): …` 커밋, 권장 나머지는 follow-up 이슈(area:A)
2. `git push -u origin feature/FR-1d-learn-room` (timeout 600000) → `gh pr create --base develop --title "feat(FR-1d): 배우기 방·스텝퍼·모션 끄기·선택 단원" --body-file .harness/pr-FR-1d.md` → ccd_pr bind
3. `node scripts/codex-review.mjs <PR> --request --wait --status` 백그라운드 → COMPLETE까지, 머지는 사람

## 막힌 점 · 주의

- 공통 파일(`useReducedMotion.js`·`main.css`·`ErrorCode`·V78·`FlowSequence`(B)·설정 절) → PR @JoonseobKim
- FR-1g 머지 뒤 MapRoom `markMapSeen()` 한 줄
- 스크린샷: 로컬 공유 DB의 다른 브랜치 Flyway로 BE가 안 뜸
- AC47 테스트는 KST 자정 무렵 실행하면 흔들릴 수 있음 (서브에이전트 보고)
