# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-15 19:34 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/NU-1a-tokens-fonts

## 현재 기능

NU-1 새 UI "물음길" spec **APPROVED (김동환 12-15)** · `docs/specs/NU-1-new-ui-question-path.md` · 브랜치 `feature/NU-1a-tokens-fonts` (spec·로드맵 NU-1a~h·결정로그·기획서 7.10·WBS·간트 커밋됨) · 다음 `/implement NU-1a` Opus/high

## 진행

- [x] 시안 캔버스(slug 149d4dc1-…) 보드 10개 구현 메모 → spec AC 9+9+5+5+6+5+5+4+5개, 1.1절 기본값 7개
- [x] 로드맵 트랙 `7 새 UI` NU-1a~h (12/16~12/18), O-1b·ST-1 행에 "NU-1h 뒤" 메모, `roadmap.mjs --check` ✅
- [x] spec 승인 → `feature/NU-1a-tokens-fonts`에 `docs(NU-1): spec 승인` 커밋·push
- [ ] NU-1a 구현 (AC-A1~A9)

## 바로 다음 할 일

1. `/clear` 뒤 `/implement NU-1a`: `frontend/src/assets/main.css` 팔레트(spec 5.2)·글꼴(5.1, `npm i @fontsource/noto-sans-kr @fontsource/space-grotesk @fontsource/jetbrains-mono`, IBM Plex 제거)·반경·그림자·글자(5.3), `tokens.spec.js`·`fonts.spec.js`·`uiBans.spec.js`(infinite 허용 목록) 먼저 red, `ossLicenses.js`·`NOTICE`, `frontend/CLAUDE.md` 금지 목록(5.4)
2. 레인 2개(spec 1.2): NU-1a 머지 뒤 레인 ②로 NU-1b 시작 (`node scripts/lane.mjs new NU-1b --open`, 사용자 승인 뒤)

## 막힌 점 · 주의

- 막힌 점 없음. ST-1 A 몫(사전 분석·07·08·#251)은 NU-1 뒤
- 12/18까지 NU-1h 머지해야 O-1b 최종 배포·12/19 스크린샷에 맞음. 밀리면 NU-1h → NU-1g 목록·폼 연출부터 뺀다
- demo.mjs `--ci`는 `reducedMotion: 'no-preference'` — 연출이 장면 선택자 클릭을 막지 않게 (AC-G1). 레인에서는 npm install 금지 → 글꼴 패키지는 NU-1a(메인)에서만
