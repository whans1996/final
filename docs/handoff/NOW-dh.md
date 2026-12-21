# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-21 23:33 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/FR-1a-rooms

## 현재 기능

**FR-1a 분석 방 네 개** (12/22, A) · 브랜치 `feature/FR-1a-rooms` · **PR #584** · 지금 단계: **Codex 3차 지적 2건 반영 4f6f07fd push, 재리뷰 대기 (재리뷰 3회)** → COMPLETE면 FR-1d
정본: spec `docs/specs/FR-1-flow-redesign.md` 0절·2.1절 AC1~AC14, 10절 "12-21 FR-1a 구현 중 정함". 사용자 "전부다 머지전까지 실행시켜": PR·Codex COMPLETE까지, 머지는 사람

## 진행

- [x] FR-1a 구현·테스트 (72b26385), AC10 시연 장면 (5c87f4f5), 문서 (e74e8817), develop 병합 (6578f48b)
- [x] reviewer 반드시 수정 4건 + 권장 8건 반영 (93302ac3): 방 이동에 서랍·대화 유지(`JourneyRail`·`LearnRoom` KEEP), 방 이동 시 `reloadJourney`, 배우기 보기 keep-mounted, 스택·서랍 카드 코드/AI 표시, 예측 숨김, 이름 route 쿼리 누수, 포커스 복귀
- [x] PR #584 생성, CODEOWNERS 새 폴더 줄(d0dd7c6a), Codex 1차 지적 3건 반영(b2086767: 서랍 카드 줄 분석 범위 `fetchAnalysisConcepts`, 한 문장 수준 요약, `keepRoomQuery`), 2차 2건(7f93c90c: 다음 할 일 링크 유지 쿼리, 한눈에 방 흐름 만들기 실패 사유), 3차 2건(4f6f07fd: `ctx.jobFocus` 공유, 서랍 카드 줄 유지 쿼리)
- [x] 후속 이슈: AC13 → #579, 권장 나머지 → #582. PR 본문 초안 `.harness/pr-FR-1a.md` (Roadmap: FR-1a, @JoonseobKim 멘션)
- 세션 배치: 메인 FR-1a→FR-1d · 레인 fr-1c·fr-1e·fr-1g·fr-1h (각 레인 NOW `NOW-dh.<레인>.md`)

## 바로 다음 할 일

1. `node scripts/codex-review.mjs 584 --request --wait --status`(백그라운드) 결과 확인 → FINDINGS면 실패 테스트부터 고쳐 push·재요청, COMPLETE면 NOW에 `Codex ✅ <sha>` 후 완료 표시 커밋(spec·로드맵·WBS·간트 FR-1a 행)
2. FR-1d: FR-1a 끝에서 `git switch -c feature/FR-1d-learn-room`, FR-1c가 develop에 없으면 예약 커밋 `3d06deb2`만 `git cherry-pick`, spec 2.4절 AC41~AC52, MapRoom에 `markMapSeen()`은 FR-1g 머지 뒤
3. 머지 순서(사람): FR-1a→FR-1d, FR-1e→FR-1f, FR-1g→FR-1b

## 막힌 점 · 주의

- 스크린샷 못 찍음: 로컬 DB에 다른 브랜치 Flyway `seed demo data`가 적용돼 이 브랜치 BE가 안 뜬다 (공유 DB라 repair 안 함)
- 예전 route 이름 `analysis-detail`은 한눈에 방과 같은 경로의 이름 전용 기록. 새 코드는 `roomLink`·`codeLink`
- FR-1g 레인: FR-1a가 `DashboardView.spec.js`·`MyProjectsPanel.spec.js` 기대 주소만 바꿈
