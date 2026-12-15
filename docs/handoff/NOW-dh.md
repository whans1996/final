# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-15 19:59 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/NU-1a-tokens-fonts

## 현재 기능

NU-1a 새 UI "물음길" ① 토큰·글꼴·금지 목록 · spec `docs/specs/NU-1-new-ui-question-path.md` (APPROVED) · 브랜치 `feature/NU-1a-tokens-fonts` · Opus/high · AC-A1~A9 green, 화면 확인 → `/pr-review` 차례

## 진행

- [x] red: `tokens.spec.js`(팔레트·별칭·대비·반경·그림자·글자·움직임·장식색 글자 금지), `fonts.spec.js`, `uiBans.spec.js`(infinite 허용 목록 vn-glow-dot·vn-ring), 새 `content/__tests__/ossLicenses.spec.js`
- [x] green: `main.css` 물음길 팔레트(primary-soft·상태 색은 대비 계산해 spec 5.2 표에 적음), Noto Sans KR·Space Grotesk·JetBrains Mono(@fontsource, IBM Plex 제거), `ossLicenses.js`·`NOTICE`, `frontend/CLAUDE.md` 금지 목록·토큰 문단, UV-1·WP-12a spec 대체 메모, 산출물 01·06 토큰 줄
- [x] `verify.mjs fe` 통과 (lint·test·build)
- [ ] ui-verifier로 라이트·다크 화면 확인 (글자 17px·반경 10으로 넘침 없는지)
- [ ] `/pr-review` → PR (본문 `Roadmap: NU-1a`, 공통 파일이라 @JoonseobKim 멘션)

## 바로 다음 할 일

1. FE dev 서버(`cd frontend && npm run dev`) + BE local로 `ui-verifier`: `/`, `/dev/components`, `/login`, `/dashboard` 라이트·다크 1280·390 — 가로 스크롤·잘린 글자 확인
2. `/pr-review` (reviewer·verifier). PR 본문 `Roadmap: NU-1a`, 공통 코드 변경(main.css·uiBans·tokens·fonts·ossLicenses·CLAUDE.md) @JoonseobKim
3. NU-1a 머지 뒤 레인 ②로 NU-1b (`node scripts/lane.mjs new NU-1b --open`, 사용자 승인 뒤)

## 막힌 점 · 주의

- 막힌 점 없음. `font-semibold`가 600→700, 본문이 16→17px로 바뀌어 화면 전체 글자가 조금 커진다 (의도, spec 5.3)
- OG 이미지(`public/og-image.png`)는 다시 찍지 않았다 (`scripts/og-image.html` 글꼴 경로만 Noto로). 새 모양은 NU-1c/d에서
- 레인에서는 npm install 금지 → 글꼴 패키지 교체는 이 브랜치에서 끝남
