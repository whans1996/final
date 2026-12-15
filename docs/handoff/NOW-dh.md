# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-15 23:00 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/NU-1c-app-shell

## 현재 기능

NU-1c 새 UI "물음길" ③ 앱 셸 · spec `docs/specs/NU-1-new-ui-question-path.md` AC-C1~C5 + AC-G · 브랜치 `feature/NU-1c-app-shell` · PR #521 · Opus/high

## 진행

- [x] AC-C1~C5 전부 (C1 헤더 `QLogo` 24px decorative는 #523 머지 뒤 `git merge origin/develop`로 받아 넣음, 로드맵 충돌은 NU-1b 행 develop·NU-1c 행 이 브랜치로 해결)
- [x] 파비콘을 QLogo 16px 규칙(획 120/6.7·끝점 r 획×0.62·끝점 앞 틈)으로 다시 그림, `favicon.spec.js`가 QLogo.vue 경로·계산과 비교
- [x] AC-G1 demo `--ci` 6장면, AC-G2 16조합 0건, reviewer·ui-verifier 반영 (옆 메뉴 노트북 높이 스크롤)
- [x] 완료 표시: spec 체크, 로드맵·WBS·간트 NU-1c 12/15 ✅, NU-1e 12/17 → 12/16 당김 (NU-1b·c 하루 일찍)

## 바로 다음 할 일

1. PR #521 push 뒤 CI 초록·Codex COMPLETE 확인 (`node scripts/codex-review.mjs 521 --request --wait`) → 사람이 GitHub에서 머지
2. 머지일이 12/15가 아니면 다음 `/pickup`이 로드맵·WBS·간트 NU-1c 끝 날짜를 머지일로 고친다
3. 다음 레인 ① 항목 NU-1d 랜딩 (`/clear` 뒤 `/implement NU-1d`), 레인 ② NU-1e는 12/16 시작

## 막힌 점 · 주의

- 로고가 헤더 24px·파비콘에서 "2."처럼 읽힘 (spec 1.1절 5·9절) — 모양 변경은 사람 판단. spec대로 굵기만 맞춤
- 흔들리는 테스트 #519 (QuizView 색종이, 무관)
