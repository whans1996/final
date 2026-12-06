# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 10:46 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-12b-shell

## 현재 기능

**WP-12b 셸·화면 개편** · 브랜치 `feature/WP-12b-shell` · spec `docs/specs/WP-12b-shell.md` **APPROVED** (12-05) · 로드맵 **12/06~12/08** · Opus/high
(WP-12a는 PR #390 머지 ✅. EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ AC1~AC30 전부 green (12-06 AC18 돌아가기·AC19~21 `/help`·AC22 다시 시도·AC23 BaseTabs 게시판 탭·AC24 `HeaderSearch stacked`)
- ✅ 산출물 06(2-1 셸·SC-01·10·14·16·35)·01(F-29b 행, WP-12b 행), spec 체크리스트 red·FE 구현 체크
- ✅ ui-verifier 문제 0, verify all 통과, contract-checker 불일치 0
- ✅ reviewer 반드시 2(Caddy 봇이 og-image.png를 OG HTML로 바꿈·FAQ 공개 범위)·권장 8 반영 (bb98c1e·e7d90fa)

## 바로 다음 할 일
1. **PR #398** (head `0f7ee69`): Codex 1차 FINDINGS 2건(P1 `router/navigation.js` `defaultStorage` sessionStorage getter 예외, P2 `utils/commandItems.js` 검색어 50자 → `searchTargets.js` `KEYWORD_MAX`) 고쳐 push, 재리뷰 대기 `node scripts/codex-review.mjs 398 --request --wait --status`(background, 재리뷰 1회)
2. CI `gh pr checks 398` 초록 + Codex ✅ → 완료 표시 커밋 `docs(WP-12b): 완료 표시 (spec DONE)`: spec 헤더 `DONE (PR #398)`, 로드맵 WP-12b 끝 = 머지일, 04 WBS·05 간트 같은 행 → 머지는 사람이 GitHub에서

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- 공통 테스트 `ProdProfileApiTest`: `.env`의 ADMIN_BOOTSTRAP_EMAIL을 빈 값으로 덮음(PC마다 실패하던 것) → PR @whans1996
- A 파일·공통(`SecurityConfig`·Caddyfile·compose·route·`AnalysisListView`·`BaseTabs`·`AppShell`·`viewTestUtils`) 변경 → PR에서 @whans1996
- AC23: 패널은 지금 탭 것만 그려 다른 탭 aria-controls는 비움(spec 문구 고침)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
