# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-04 20:25 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-1-visibility-security

## 현재 기능

**WP-1 공개 범위·보안** · 브랜치 `feature/WP-1-visibility-security` · spec `docs/specs/WP-1-visibility-security.md` APPROVED · 이슈 #356 · PR① AC1~AC14 **PR #374** 열림, Codex 재리뷰 1회 FINDINGS(P2 2건) 고침 `30a8e6c` → push·재리뷰 중

## 진행
- ✅ BE·FE AC1~AC14, 산출물 01·03·06, ui-verifier 통과
- ✅ `/pr-review` 2~4단계: verifier all 통과, contract-checker 실질 0건(JSDoc 2건 고침), reviewer 반드시 1건(`TeamMapper.xml` `teamAnalysisSelect` 풀이 수 HIDDEN 제외 + `TeamUnderstandingView` HIDDEN 본인 행 유지, `09cac8a`)·권장 2건(prod `${UPLOAD_DIR:}`, 미리보기 삭제 404 테스트, `a73603b`) 반영
- ✅ PR 설명 `.harness/pr-WP-1.md` (`Roadmap: WP-1 (일부)`, `Refs #356`, @JoonseobKim). `SCREENSHOTS` 자리는 push 뒤 `node scripts/pr-screens.mjs` 출력으로 바꾼다

- ✅ Codex P2 2건(AC 위반이라 이 PR에서): 분석 공개 GET 잘못된 토큰 401(`JwtAuthenticationFilter`·`SecurityConfig.REJECT_INVALID_TOKEN_GET_PATHS`), `TeamProjectView` HIDDEN 본인만 풀었을 때 표 유지. 다른 공개 GET 확대는 #376

## 바로 다음 할 일
1. Codex 루프: `node scripts/codex-review.mjs 374 --request --wait --status` (run_in_background). 첫 자동 리뷰가 failed라 STALE → 재요청 중. FINDINGS면 /pr-review 8-3 규칙(P1·AC·보안만 이 PR, 나머지 P2는 follow-up 이슈)
2. `gh pr checks 374`로 CI 초록 확인. 실패면 `gh run view --log-failed` 요약
3. COMPLETE + CI 초록이면 10단계 완료 표시 커밋 — 단 PR①은 `Roadmap: WP-1 (일부)`라 spec DONE·로드맵 끝 날짜는 PR② 때. PR①에서는 spec 구현 체크리스트 PR① 칸만 체크
4. 사람이 GitHub에서 머지 → PR②(AC15~AC23 비밀 링크, V32 이후)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 공통 파일(`SecurityConfig`·`application-prod.yml`·`ProdProfileGuard`·`R__seed_demo_data.sql`·V31·openapi.json, FE `tailwindMigration.spec.js`) → PR에서 @JoonseobKim 멘션
- 연결 안 한 본인은 서버가 `me.analysis` null을 준다 → "내 상태"는 `participating`으로 먼저 가른다
- WP-4는 `.claude/worktrees/wp4`에서 진행 중. V31은 이 브랜치 → WP-4·PR②는 V32 이후
