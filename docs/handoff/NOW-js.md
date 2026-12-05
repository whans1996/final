# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-05 20:31 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UV-1-ui-v2-tokens

## 현재 기능

**UV-1 UI v2 토큰 교체** · 브랜치 `feature/UV-1-ui-v2-tokens` · spec `docs/specs/UV-1-ui-v2-tokens.md` **APPROVED** (12-05) · 로드맵 12/05~12/06, 12/06 B→A 넘겨주기 · Opus/high
(EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3 끝나 push됨, AC4는 12/14 동결 뒤. 그 브랜치 NOW에 상세)

## 진행
- ✅ spec 승인 (12-05), 사용자 결정 4개 → 결정로그 12-05 행
- ✅ AC1~AC9: `tokens.spec.js`(v2 팔레트·on-highlight·highlight-line·대비 20쌍·반경 2px·그림자·소스 검사 AC6~AC9)·`fonts.spec.js`(IBM Plex) red→green, `verify fe` 통과, dist에 IBM Plex woff2만
- ✅ 글꼴 패키지 교체(@fontsource/ibm-plex-sans-kr·mono), main.css v2, class 교체(BaseBadge·ConceptLevelTabs·AnalysisFilesTab·ChallengeProgressNotice·Gallery·LandingHero → text-on-highlight, CodeViewer·ShikiCode → bg-highlight-line, NotificationBell → text-on-solid #354)
- ✅ NOTICE·frontend/CLAUDE.md·F-29a spec 한 줄·산출물 06·01. spec에 구현 중 결정 3개 기록(shadow-1 = `0 0 #0000`, 미니맵 설정 레이어는 `--color-highlight` 유지, LandingHero 추가)
- ⬜ AC10 화면 점검

## 바로 다음 할 일
1. BE(local)·FE dev 서버 띄우고 `ui-verifier`로 AC10: `/`·대시보드·`/concepts`·분석 상세 코드 탭(줄 강조 `?lines=`)·커뮤니티 글·`/dev/components` × 라이트·다크 × 1280·375 (콘솔 에러·가로 스크롤·다크 흰 덩어리·형광펜 위 글자)
2. 문제 없으면 spec 체크리스트 ui-verifier 체크 → `/pr-review` (PR 본문 `Roadmap: UV-1`, `Closes #354`, @whans1996)

## 막힌 점 / 결정 필요
- 없음

## 주의
- A 파일(AnalysisFilesTab·ChallengeProgressNotice·CodeViewer) class를 바꿨으므로 PR에 @whans1996. 공통(main.css·BaseBadge·NotificationBell)도 바꿈. 12/06 안에 머지해야 넘겨주기가 맞는다
- v2에서 primary·accent가 둘 다 잉크라 구조 그래프 controller·service 레이어 띠 색이 같아진다 (레이어 색 정리는 WP-12)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다. 과금 LLM 호출은 사용자 승인 뒤에만
