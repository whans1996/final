# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-22 00:12 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/FR-1d-learn-room

## 현재 기능

**FR-1d 배우기 방** (12/21~12/23, A) · 브랜치 `feature/FR-1d-learn-room` (FR-1a 끝 576e3ab1에서, PR 전) · 지금 단계: **FE AC41~AC49·AC51 green·커밋(e73c778c까지), BE 선택 단원(AC46~48) 서브에이전트가 verify be 중(backend/ 미커밋)**
정본: spec `docs/specs/FR-1-flow-redesign.md` 2.4절 AC41~AC52, 모양 `docs/specs/FR-1-ui.md` 4.8·5절. FR-1a PR #584는 CI 초록·Codex ✅ → 사람 머지 대기

## 진행

- [x] FR-1c 예약 커밋 cherry-pick (45eca3bb, `CUSTOM_UNIT` 단계)
- [x] AC43 모션 끄기 (4fef03f9): `useReducedMotion` = OS·`vn.motion`·`?motion=off`, `<html class="vn-motion-off">`, 설정 화면 `MotionSettingSection`
- [x] AC42·AC44·AC45 (5be0c135): `FlowSequence`·`CodeViewer` `trace`(way 색), `FlowReadStep` ←/→·FactBadge, `utils/quizGrounding`(흐름 확인·분석 퀴즈·QuizView)
- [x] AC41·AC48·AC51 (31cfed5f): `FlowUnitHome` 다음 추천 카드, `FlowUnitRow` "내가 고른 코드", `FlowCelebration`
- [x] AC49 테스트 (rooms spec)
- [ ] AC46~AC48 BE: `POST /api/analyses/{id}/flow-units/custom`, V78 `source`·`created_by`, `ANALYSIS_038` (서브에이전트 결과 대기, 작업 트리에 backend/·docs/conventions.md·03-ERD 변경)
- [x] AC46 FE (b6d0edad·e73c778c): `CustomUnitPicker`(지도 방 파일 보기), `createCustomFlowUnit`, 만들면 `/learn/:unitId`, `FlowUnitView` PENDING 2초 폴링·FAILED 문구, 목록 "만드는 중"
- [x] 문서: 화면설계서 SC-07·19, spec 10절·3·4절(BE 계약: 단원 `status` PENDING/DONE/FAILED, 번호 101부터)
- [나중] AC50 시드 카드 애니메이션, AC52 작은 지도 겹치기

## 바로 다음 할 일

1. BE 서브에이전트 결과 확인 → `node scripts/verify.mjs be` 요약 확인 → `feat(FR-1d): AC46~AC48 선택 단원 API` 커밋 (openapi.json 포함)
2. contract-checker로 `createCustomFlowUnit`·응답 `source`·`status`가 openapi.json과 맞는지 확인
3. develop 병합(`git merge origin/develop`) → /pr-review → PR(`Roadmap: FR-1d`, 본문 "FR-1a 머지 뒤 develop 병합 필요") → Codex 루프

## 막힌 점 · 주의

- 공통 파일 `composables/useReducedMotion.js`·`assets/main.css` 바꿈 → PR에서 @JoonseobKim 멘션
- FR-1g 머지 뒤 MapRoom에 `markMapSeen()` 한 줄 (fr-1g 레인 요청)
- 스크린샷: 로컬 공유 DB의 다른 브랜치 Flyway 때문에 BE가 안 뜰 수 있음
