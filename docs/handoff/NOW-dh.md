# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-08 11:31 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-5-code-map

## 현재 기능

**WP-5 코드 지도** · 브랜치 `feature/WP-5-code-map` · spec `docs/specs/WP-5-code-map.md` APPROVED · 이슈 #364 · PR① 시연 화면(AC1~AC14) **구현·검증 끝, PR 생성 단계**

## 진행
- ✅ AC1~AC4 BE, AC5~AC13 FE, AC14 scenes.mjs (로컬 `demo.mjs --ci` 6장면 통과), 산출물 06 SC-07 + 스크린샷
- ✅ contract-checker(JSDoc만), ui-verifier(툴팁 넘침), reviewer(중간 5·낮음 9) 반영 609596a. 남긴 것: #432 .tsx·.jsx 줄 범위, #433 line_count 컬럼(PR③). 저장 steps JSON의 null 키 3개는 값이 없어 그대로(PR 본문에 근거)
- ✅ origin/develop 합침 (openapi 재생성 변화 없음)
- ⏳ push → PR

## 바로 다음 할 일
1. `gh pr create --base develop` 제목 `feat(WP-5): 코드 지도 PR① 시연 화면 (AC1~AC14)`, 본문에 `Roadmap: WP-5 (일부)`, `Refs #364`, 공통 코드 변경 @JoonseobKim(ConceptMapper.xml·ConceptAppearanceResponse·ConceptAppearances.vue·utils/structureGraph.js·components/graph/*·replay/ShikiCode.vue·FlowReplay.vue), AC14 배지 E2E WP-14 이관(결정로그 12-08) 사람 확인 요청
2. `node scripts/codex-review.mjs <PR> --request --wait` → FINDINGS면 반영, CI 초록 확인. 머지는 사람이 GitHub에서
3. 머지 뒤 PR② `feature/WP-5-map-zoom` (AC15~AC22, #121, #432 흡수 검토)

## 막힌 점 / 결정 필요
- AC14 단계 배지 E2E WP-14 이관은 구현 중 결정 → PR에서 사람 확인

## 주의
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 이 세션 것이 아님 → 커밋하지 않는다
- BE `local,demo`(vibenote_e2e)가 8080에 떠 있음(백그라운드). 필요 없으면 끈다
- 부하가 크면 무관한 FE 테스트(QuizView·AnalysisRequest)가 시간 초과로 한 번씩 실패 → 단독 재실행으로 확인
