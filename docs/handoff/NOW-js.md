# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 10:10 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-12b-shell

## 현재 기능

**WP-12b 셸·화면 개편** · 브랜치 `feature/WP-12b-shell` · spec `docs/specs/WP-12b-shell.md` **APPROVED** (12-05) · 로드맵 **12/06~12/08** · Opus/high
(WP-12a는 PR #390 머지 ✅. EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ 필수 전부(AC1~AC8·AC13·AC16·AC17) + 나중 AC9~AC12(명령창·`?`)·AC14·AC15(제목·포커스)·AC25~AC30(OG, BE·Caddy·`deploy.test.mjs`)
- ✅ ui-verifier 랜딩(투어 이름 겹침 고침). 회원 셸 메뉴는 인증 파일 만료로 못 봄
- ✅ AC18 개념 상세 돌아가기(앱 안 → "← 돌아가기"+Esc, 입력창 Esc 무시)
- ✅ AC19~AC21 `/help`(HelpView FAQ 6·단축키·문의→`/community/write?board=FREE`)·닉네임 메뉴·드로어·푸터 진입점
- ✅ AC22 목록 실패 다시 시도(ConceptList·PostList·Feed(더 보기 자리)·A `AnalysisListView` 실패한 쪽)
- ✅ AC23 `BoardTabs`→`BaseTabs`(`item.attrs`로 data-board, 검색 줄·목록이 탭 패널)
- ✅ AC24 `HeaderSearch stacked`(🔍 펼친 줄 두 줄·44px, 640 이상 한 줄)
- AC 전부 green → 마무리(ui-verifier·산출물·/pr-review)

## 바로 다음 할 일
1. ui-verifier: `/help`·`/community` 탭 ←→·375px 🔍 검색 줄 넘침·명령창 (회원 셸은 인증 파일 만료라 비회원)
2. 산출물 06 화면설계서 SC-01(투어)·2-1절 셸(메뉴 3묶음·명령창·`?`)·SC-35 도움말·SC-14 탭, spec 체크리스트 → `/pr-review`

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- 공통 테스트 `ProdProfileApiTest`: `.env`의 ADMIN_BOOTSTRAP_EMAIL을 빈 값으로 덮음(PC마다 실패하던 것) → PR @whans1996
- A 파일·공통(`SecurityConfig`·Caddyfile·compose·route) 변경 → PR에서 @whans1996
- 산출물: 06 화면설계서 SC-01 156행 GSAP 연출 설명을 투어로 바꾸기(아직 안 함)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
