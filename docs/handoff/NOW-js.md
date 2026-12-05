# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-05 20:40 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UV-1-ui-v2-tokens

## 현재 기능

**UV-1 UI v2 토큰 교체** · 브랜치 `feature/UV-1-ui-v2-tokens` · spec `docs/specs/UV-1-ui-v2-tokens.md` **APPROVED** (12-05) · 로드맵 12/05~12/06, 12/06 B→A 넘겨주기 · Opus/high
(EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3 끝나 push됨, AC4는 12/14 동결 뒤. 그 브랜치 NOW에 상세)

## 진행
- ✅ AC1~AC9 (abd6705): v2 팔레트·on-highlight·highlight-line·IBM Plex·반경 2px·선 그림자, class 교체, 소스 검사, 문서(NOTICE·frontend/CLAUDE.md·F-29a·산출물 06·01)
- ✅ AC10 ui-verifier: 6화면 × 라이트·다크 × 1280·375 = 28장, 콘솔 에러·가로 스크롤 0, IBM Plex 로드, 형광펜 위 검정 글자·다크 코드 줄 투명 노랑 확인. 미확인: 분석 상세 코드 탭(test1 계정에 분석 없음, 랜딩 샘플로 대신), 알림 배지·대화상자 선(단위 테스트로 대신)
- ✅ develop 자동 병합 (WP-2b #387 포함)

## 바로 다음 할 일
1. `/clear` 뒤 `/pr-review` (Opus/high): PR 본문 `Roadmap: UV-1`, `Closes #354`, @whans1996 (공통 main.css·BaseBadge·NotificationBell + A 파일 AnalysisFilesTab·ChallengeProgressNotice·CodeViewer), 12/06 안에 머지
2. PR 본문에 "구현 중 결정 3개"(shadow-1 = `0 0 #0000`, 미니맵 설정 레이어 `--color-highlight` 유지, LandingHero 추가)와 미확인 화면 항목 적기

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: 이 맥에서 NOW가 바뀐 push는 pre-push 하네스 레인 테스트 4개가 macOS 임시 폴더 링크(/var → /private/var) 때문에 실패한다. `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`로 돌리면 통과 (하네스는 A 영역, 고치지 않음)
- v2 결과(WP-12에서 정리): surface = bg라 `bg-surface` 칩이 `bg-bg` 상자 안에서 바탕이 안 보임(PostAttachment 언어·수준 칩 등), primary·accent가 둘 다 잉크라 구조 그래프 controller·service 레이어 띠 색이 같음
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다. 과금 LLM 호출은 사용자 승인 뒤에만
