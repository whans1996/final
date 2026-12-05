# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-06 01:35 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-8-job

## 현재 기능

**WP-8 직무** (#362) · 브랜치 `feature/WP-8-job` · spec `docs/specs/WP-8-job.md` **APPROVED** (12-05) · 로드맵 12/06 · Opus/high

## 진행
- ✅ AC1~AC26 구현, `verify.mjs all` 통과, contract-checker(코드 불일치 없음)·reviewer(반드시 수정 없음) 지적 반영 b76f050 (공채속보 직무 단위 3초 상한·동시 요청 한 번·자정 만료 등)
- ✅ PR 본문 초안 `.harness/pr-WP-8.md` (Roadmap 검사 통과), spec 테스트 표 실제 이름으로 수정(미커밋)
- ⏳ ui-verifier 재실행 중 (BE local+demo :8080, FE :5173 백그라운드). 데이터: 분석 #49(새싹개발자, mock), 팀 15 프로젝트 6, 새싹 희망 직무 DB, `.harness/auth-wp8-{hero,bear}.json`

## 바로 다음 할 일
1. ui-verifier 스크린샷(`.harness/screens/*`)을 `docs/산출물/screens/WP-8-SC-04-job-map-{desktop,mobile}.png` 등으로 복사 → `06-화면설계서.md` SC-04(275줄 아래)·SC-07·SC-19·SC-29 절에 `<img>` → spec 체크리스트 ui-verifier [x] → 커밋 `docs(WP-8): …`
2. `git push -u origin feature/WP-8-job` (pre-push 전체 검증, timeout 600000) → `gh pr create --base develop --title "feat(WP-8): 직무 — 희망 직무·역량 지도·직무 강조·팀 분포·고용24 공채속보" --body-file .harness/pr-WP-8.md` → `node scripts/pr-screens.mjs …`로 스크린샷 절 채워 `gh pr edit`
3. `node scripts/codex-review.mjs <PR> --request --wait --status` (run_in_background) 루프, COMPLETE면 완료 표시 커밋(spec DONE, 로드맵·WBS·간트 12/06). 머지는 사람

## 막힌 점 / 결정 필요
- 사람: `~/.vibenote/.env`에 `WORK24_RECRUIT_AUTH_KEY` 넣고 로컬 확인 (키는 채팅·커밋 금지)
- 사람 확인: 고용24 "세부화면 링크는 사전 허락" 조항 → 검색 딥링크(AC16) 유지 여부, AC23 "내 정보에서 고르기" 링크 (spec 9절, PR 본문)

## 주의
- 테스트는 `app.work24.recruit-auth-key=`로 고용24를 부르지 않는다 (IntegrationTestBase)
- curl 쿠키 저장 파일 값 끝 `\r` 때문에 storageState가 거부됐었다 → trim해서 다시 만듦
- 공통 파일 → PR에서 @JoonseobKim (본문에 표). 레인 wp4(WP-4) 동시 진행
