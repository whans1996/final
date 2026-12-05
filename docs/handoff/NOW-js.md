# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-05 20:54 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UV-1-ui-v2-tokens

## 현재 기능

**UV-1 UI v2 토큰 교체** · 브랜치 `feature/UV-1-ui-v2-tokens` · spec `docs/specs/UV-1-ui-v2-tokens.md` **APPROVED** (12-05) · 로드맵 12/05~12/06, 12/06 B→A 넘겨주기 · Opus/high
(EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3 끝나 push됨, AC4는 12/14 동결 뒤. 그 브랜치 NOW에 상세)

## 진행
- ✅ AC1~AC10 구현·화면 점검 (abd6705, 9fde4ef)
- ✅ /pr-review: reviewer 반드시 1(다크 랜딩 형광펜 글자, 칠하기 전 #111/#111) + 권장 3개(소스 검사 보강·다크 primary-soft #2a2a2a·그래프 service/other 레이어 색) 반영 (7707121), verify fe 통과
- ✅ 스크린샷 `docs/산출물/screens/UV-1-*` 8장 + 06 2-1절 표
- 🔨 PR 생성 (사용자 확인 대기) → CI·Codex 루프

## 바로 다음 할 일
1. 사용자 확인 뒤 `gh pr create --base develop --title "feat(UV-1): UI v2 토큰 교체 (종이·잉크·형광펜, IBM Plex)" --body-file .harness/pr-UV-1.md`
2. `node scripts/codex-review.mjs <PR> --request --wait --status` (background) → COMPLETE면 10단계 완료 표시(spec DONE·로드맵·WBS·간트 UV-1 행 끝 12/05~06)

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: 이 맥에서 NOW가 바뀐 push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push` (하네스 레인 테스트가 /var → /private/var 링크로 실패, 하네스는 A 영역)
- verify all: BE `ProdProfileApiTest` AC2가 이 PC에서만 실패 — `application.yml`이 `~/.vibenote/.env`를 읽어 ADMIN_BOOTSTRAP_EMAIL이 prod 테스트에 들어가 WP-2 가드가 막음. A 테스트의 환경 의존, CI는 통과 예상
- PR에 @whans1996 (A 파일 AnalysisFilesTab·ChallengeProgressNotice·CodeViewer, 공통 main.css·BaseBadge·ConceptLevelTabs·package.json). 12/06 안에 머지
- WP-12로: surface = bg라 `bg-surface` 칩이 `bg-bg` 상자 안에서 바탕이 사라짐(PostAttachment), shadow-2 잉크 선 + border 이중선
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다. 과금 LLM 호출은 사용자 승인 뒤에만
