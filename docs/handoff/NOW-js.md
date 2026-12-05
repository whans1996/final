# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-05 22:26 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-12b-shell

## 현재 기능

**WP-12b 셸·화면 개편** · 브랜치 `feature/WP-12b-shell` · spec `docs/specs/WP-12b-shell.md` **APPROVED** (12-05) · 로드맵 **12/06~12/08** · Opus/high
(WP-12a는 PR #390 12-05 머지 ✅ · `handoff` #392. EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ spec 초안 AC1~AC30 (2.1 랜딩 투어·지원 스택 / 2.2 메뉴 3묶음·⌘K·`?` / 2.3 scroll·제목·포커스·N6·Caddy 캐시 / 2.4 U5·U7·U13·U19·U20 / 2.5 R11 OG BE 3개)
- ✅ 12-05 사용자 결정 4개 반영: 대시보드 맨 위 + 내 코드·오늘 할 학습·함께, OG = 사이트 기본 + 공개 분석·프로필, 명령창 = 화면 이동 + 검색(최근 본 것 없음), 랜딩 data-reveal·GSAP 제거
- 필수: AC1~AC8·AC13·AC16·AC17 / 나머지 나중

## 바로 다음 할 일
1. ✅ spec 승인 커밋·push 완료
2. `/clear` → `/implement WP-12b`: 필수부터 (AC1~AC7 `LandingHeroTour.vue`·`LandingSupportedStacks.vue`·GSAP 제거 → AC8 `NAV_GROUPS` → AC13·AC16 `router/navigation.js` → AC17 Caddyfile)
3. 새 화면 번호 SC-35(`/help`)는 WP-3가 SC-34를 쓰므로 머지 때 다시 확인

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: 이 맥에서 NOW가 바뀐 push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`. push 검증 중에는 작업 트리를 고치지 않는다
- verify all: BE `ProdProfileApiTest` AC2가 이 PC에서만 실패 (`~/.vibenote/.env`의 ADMIN_BOOTSTRAP_EMAIL). A 테스트의 환경 의존
- A 파일(route 7개 `meta.title`·group, `AnalysisListView`)·공통(`SecurityConfig`·Caddyfile·compose) 변경 → PR에서 @whans1996
- local DB에 ui-verifier가 만든 임시 계정(`ui12a…@example.com`)이 남아 있다
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
