# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-30 01:12 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/SD-1-landing-sample

## 현재 기능

**SD-1 랜딩용 샘플 분석 데이터 (B LP-1용)** · spec 없음(`/spec SD-1`부터) · 브랜치 `feature/SD-1-landing-sample` · 로드맵 SD-1 12/01 (B 넘겨주기 12/01)

## 진행

- ✅ L-1c PR #275 머지 (11/30 01:12 KST, 로드맵 끝 11/30 그대로). Codex ✅ 4a20a32
- ⬜ SD-1 spec 작성 전

## 바로 다음 할 일

1. `/clear` → `/pickup` (Opus/high) → `/spec SD-1`: `docs/로드맵.md` SD-1 행(`frontend/src/views/landing/sample.json`, demo DS-02-04, 파일 2~3개 × 세 수준 + 형광펜 줄 + 카드 2~3 + 퀴즈 1 + 코드 지도)과 B LP-1 요구를 기준으로. `data/datasets.json`에서 DS-02-04 split이 demo인지 먼저 확인 (eval 금지)
2. 그다음 K-3c (12/02~12/04, 12/04 B 넘겨주기) → P-1b (12/05~12/08)
3. 같은 트랙 다음은 T-1(12/03~)이지만 11-29 합의 순서(SD-1 → K-3c → P-1b)를 먼저 한다

## 막힌 점 / 결정 필요
- 없음

## 주의
- 일정 재조정(결정로그 11-30): SD-1·K-3c 넘겨주기를 12/01·12/04로 당김. B LP-1·SF-1은 B가 정한다 (PR #275에서 @JoonseobKim 알림)
- 개발 서버 꺼 둠. local DB에 V19 적용, ui 점검용 분석 2건(21·22) 남음
- 커밋 hook에서 무관한 `WrongNoteView.spec.js` AC12 타임아웃 1회 (#267 계열)
