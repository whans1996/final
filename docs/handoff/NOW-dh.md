# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-16 00:08 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/NU-1d-landing

## 현재 기능

NU-1d 새 UI "물음길" ④ 랜딩 `/` · spec `docs/specs/NU-1-new-ui-question-path.md` AC-D1~D5 + AC-G · 브랜치 `feature/NU-1d-landing` (첫 커밋 하네스 동시 세션 상한 2→3) · Opus/high
병렬(12-15 사용자 결정): 메인 NU-1d → NU-1h, 레인 nu-1e NU-1e → NU-1f, 레인 nu-1g NU-1g. 다른 레인 폴더·NOW는 건드리지 않는다

## 진행

- [x] AC-D1 새 `views/landing/LandingHeroStage.vue` ("?" → 길 → 층 4장, QPath 2.4초 + 빛 점, 포인터 기울기) — `LandingHeroStage.spec.js` 9개
- [x] AC-D2 투어를 히어로 아래 `#sample` 절로, 수준 탭·개념 요약을 같은 패널에(`LandingHeroTour.spec.js` NU1d 5개), `--p` 펴짐(`LandingView.spec.js` NU1d 5개)
- [x] AC-D3 1366×768 가입 버튼 아래끝 629px, 390 가로 스크롤 없음 (스크린샷 `docs/산출물/screens/nu-1d/`)
- [x] AC-D4 기존 선택자·절 유지, AC-D5 동작 줄이기 끝 상태 (landing 105개 통과)
- [ ] AC-G demo `--ci`·ui-verifier 4조합·PR

## 바로 다음 할 일

1. `node scripts/verify.mjs fe` 통과 확인 → 커밋 `feat(NU-1d): …` → push
2. BE `local,demo`(DB vibenote_e2e) 띄운 채 `node scripts/demo.mjs --ci` 6장면, 스크린샷 다시 찍기(BE 502 없이) → `/pr-review`

## 막힌 점 · 주의

- 시안: 캔버스 `149d4dc1-…` `project/Q-Landing.dc.html` (보드 맨 아래 구현 메모). 시연 장면 1은 `[data-tour-step="1"][data-tour-state="playing"]` → 15초 안 2단계
- 흔들리는 테스트 #519 (QuizView 색종이, 무관): pre-push 거부되면 한 번 다시 push
