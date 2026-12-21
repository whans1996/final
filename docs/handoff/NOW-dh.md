# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-21 19:42 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/FR-1-plan

## 현재 기능

**FR-1 흐름 재설계 — 계획 PR** (12/21, A) · 브랜치 `feature/FR-1-plan` · 지금 단계: **계획 PR 올림 → 레인 fr-1c·fr-1e 기동 → 메인 FR-1a**
정본: spec `docs/specs/FR-1-flow-redesign.md`(APPROVED 12-21 사전 위임, 0절 공통 계약·AC1~AC98), 기획서 7.12 결정 1~24, 로드맵 트랙 `9 흐름 재설계`. 조사 보고서는 로컬 `.harness/reports/`(dh-home에도 있음, 커밋 금지)

## 진행

- [x] 로드맵 FR-1·FR-1a~h·넘겨주기 2행·12/23 리허설 2, WBS 6.10·간트 섹션 9, PS-1도 WBS·간트에 (ed0a1b3)
- [x] spec 한 파일(묶음별 8편 대신, 결정로그 12-21 FR-1 계획 확정 행): 방 주소·별칭 표, 서랍 맥락 props, 예약 LLM 단계 6개(FR-1c 첫 커밋), 마이그레이션 번호는 PR 직전, 파일 소유 0.6절 (0ea809d)
- [x] B `handoff` 이슈 #575 (회신 12/22 12:00, 없으면 spec 배치대로)
- [x] 끝난 레인 정리 ux-8c·ux8-spec (ux-7 미커밋·ux7a 잠김·ux-8a/8b 옛 로컬 커밋은 남김)
- [ ] 계획 PR (`Roadmap: FR-1`) CI·Codex → 사람 머지
- [ ] 레인 fr-1c(`feature/FR-1c-chat-rag`)·fr-1e(`feature/FR-1e-interview-match`) — 계획 브랜치 끝에서 원격 브랜치를 만들고 `lane.mjs new … --open`

## 바로 다음 할 일

1. 계획 PR Codex 확인 `node scripts/codex-review.mjs <PR>` → 사용자 머지
2. 메인: `git switch -c feature/FR-1a-rooms`(계획 브랜치 끝에서) → `/implement FR-1a`: `router/routes/analysis.js`에 방 4개 route·별칭 표(spec 0.1), `views/analysis/rooms/*`·`components/analysis/room/{RoomLayout,JourneyRail,SideDrawer,DrawerConceptCard,FactBadge}.vue`로 `AnalysisDetailView.vue`(1,711줄) 쪼개기, `codeLink`·`journeyNext`에 `roomLink`, `scripts/lib/demo/scenes.mjs` 장면 2~4·7. 첫 테스트 `router/__tests__/analysisRooms.spec.js` AC3 별칭 10줄
3. FR-1a 머지 뒤 FR-1d, 병행 가능: FR-1g(대시보드)·FR-1h(팀)는 파일이 안 겹침 → 레인 후보

## 막힌 점 · 주의

- REL-1 사람 작업 남음: minjun 팀 분석·`DEMO_TEAM_REPOS`, #11 "빠진 것 다시 채우기", 리허설 1 (REL-1 NOW는 `feature/REL-1-rehearsal`의 이전 판 참고)
- 예약 LLM 단계 파일(`LlmStage`·`MockLlmClient`·스키마·fixture 출처)은 FR-1c만 고친다
