# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-05 20:23 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UV-1-ui-v2-tokens

## 현재 기능

**UV-1 UI v2 토큰 교체** · 브랜치 `feature/UV-1-ui-v2-tokens` · spec `docs/specs/UV-1-ui-v2-tokens.md` **APPROVED** (12-05) · 로드맵 12/05~12/06, 12/06 B→A 넘겨주기 · Opus/high
(EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3 끝나 push됨, AC4는 12/14 동결 뒤. 그 브랜치 NOW에 상세)

## 진행
- ✅ spec 초안: AC1~AC10 (팔레트·대비·반경 2px·그림자 없음·IBM Plex·형광펜 위 글자 `on-highlight`·코드 줄 `highlight-line`·#354·색 리터럴 검사·화면)
- ✅ 사용자 결정 4개(제안값·반경그림자 포함·상태 색 유지·#354 흡수) → 결정로그 12-05 행

## 바로 다음 할 일
1. (끝남) spec 승인 커밋·push
2. `/clear` 뒤 `/implement UV-1`: `frontend/src/assets/__tests__/tokens.spec.js` PALETTE 기대값을 spec 5.2절로 바꾸고 AC3 대비·AC6·AC9 소스 검사 추가(red) → `npm i @fontsource/ibm-plex-sans-kr @fontsource/ibm-plex-mono`, pretendard·jetbrains 제거 → `main.css` 교체 → class 교체(BaseBadge·ConceptLevelTabs·AnalysisFilesTab·ChallengeProgressNotice·CodeViewer·ShikiCode·StructureGraph·NotificationBell)

## 막힌 점 / 결정 필요
- 없음

## 주의
- A 파일(AnalysisFilesTab·ChallengeProgressNotice·CodeViewer) class를 바꾸므로 PR에 @whans1996. 12/06 안에 머지해야 넘겨주기가 맞는다
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다. 과금 LLM 호출은 사용자 승인 뒤에만
