# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 10:32 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/T-1a-team-project

## 현재 기능

**T-1a 팀 프로젝트** · 브랜치 `feature/T-1a-team-project` · spec `docs/specs/T-1a-team-project.md` APPROVED (12-02) · 로드맵 T-1a 12/02~12/05 · #201·#203 흡수

## 진행
- ✅ spec 승인 커밋 + 문서 동기화 (로드맵·WBS·간트 T-1a/T-1b, 기획서, 결정로그 12-02)
- ✅ BE AC1~AC11 `e8bb537` (team·AnalysisControllerTest·OpenApiExportTest 119개 통과)
- ✅ FE AC12~AC19 + 산출물 01·03·06·conventions·CODEOWNERS `b5c70a6` (verify fe 통과, 무관한 `UserProfileView.spec.js` AC9 타임아웃 1건은 단독 재실행 통과)
- ✅ contract-checker 불일치 없음 (약 45개). 참고 반영: `api/analyses.js` `fetchAnalyses` JSDoc에 hasQuiz (미커밋)
- 🟡 push 중 (pre-push 전체 검증)

## 바로 다음 할 일
1. push 결과 확인 (실패하면 `.harness/logs/verify-*.log` 최신 파일에서 실패 테스트)
2. BE `cd backend && ./gradlew bootRun --args='--spring.profiles.active=local'` + FE `npm run dev` → 테스트 계정·팀·팀 프로젝트를 API로 만들고 Playwright 로그인 storage를 scratchpad에 저장 → ui-verifier: `/teams/{id}`(SC-23 팀 프로젝트 영역), `/teams/{id}/projects/{pid}`(SC-29), 375px·다크 → spec 체크리스트 contract·ui 칸, #250 칸(TeamDetailView·TeamAnalysisPicker) 체크
3. `/pr-review` (본문 `Closes #201` `Closes #203`, `Roadmap: T-1a`, 공통 파일 V22·ErrorCode → @JoonseobKim 멘션)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 이 PC는 oxlint가 Docker로 돈다 (지금 Docker 켜짐)
- AC18 참여 패널은 목표 문구가 없어 상세 목표 칸에만 기준 한 줄 (spec 문구 고침)
