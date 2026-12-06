# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 10:12 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-12b-shell

## 현재 기능

**WP-12b 셸·화면 개편** · 브랜치 `feature/WP-12b-shell` · spec `docs/specs/WP-12b-shell.md` **APPROVED** (12-05) · 로드맵 **12/06~12/08** · Opus/high
(WP-12a는 PR #390 머지 ✅. EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ AC1~AC30 전부 green (12-06 AC18 돌아가기·AC19~21 `/help`·AC22 다시 시도·AC23 BaseTabs 게시판 탭·AC24 `HeaderSearch stacked`)
- ✅ 산출물 06(2-1 셸·SC-01·10·14·16·35)·01(F-29b 행, WP-12b 행), spec 체크리스트 red·FE 구현 체크
- 🔨 ui-verifier(비회원 `/help`·`/community` 탭 ←→·375px 🔍 검색 줄·개념 상세 돌아가기·푸터) 실행 중

## 바로 다음 할 일
1. ui-verifier 결과 반영 (지적 있으면 해당 컴포넌트 고치고 테스트)
2. `/pr-review` (사용자 요청: 끝나면 바로 진행): verifier·reviewer·contract-checker → PR 본문 `Roadmap: WP-12b`, `Closes #368`, 공통·A 파일 @whans1996

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- 공통 테스트 `ProdProfileApiTest`: `.env`의 ADMIN_BOOTSTRAP_EMAIL을 빈 값으로 덮음(PC마다 실패하던 것) → PR @whans1996
- A 파일·공통(`SecurityConfig`·Caddyfile·compose·route·`AnalysisListView`·`BaseTabs`·`AppShell`·`viewTestUtils`) 변경 → PR에서 @whans1996
- AC23: 패널은 지금 탭 것만 그려 다른 탭 aria-controls는 비움(spec 문구 고침)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
