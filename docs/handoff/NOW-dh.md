# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-03 14:01 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/I-2-project-pitch

## 현재 기능

**I-2 소개 스크립트·기술 선택 이유·Markdown 내보내기 (프로젝트 기준)** · 브랜치 `feature/I-2-project-pitch` · spec `docs/specs/I-2-project-pitch.md` **APPROVED** (12-03) · 로드맵 I-2 12/02~12/08

## 진행
- ✅ K-3d PR #334 머지 (12/03 12:43 KST, 로드맵 끝 날짜와 같아 재조정 없음, #280 닫힘)
- ✅ I-2 spec 초안 AC1~AC17 (BE AC1~AC13: `POST·GET /api/analyses/{id}/pitch`, `GET /portfolio` text/markdown, V27 `analysis_pitches`, `LlmStage.PITCH`, 에러 `PITCH_409·429·001` / FE AC14~AC17: SC-31 탭 `?tab=pitch`, 복사, 내보내기, 면접 질문 갱신 안내)
- ✅ 사용자 결정 4개(근거 필수, 내보내기에 면접 질문까지·내 답 제외, 편집 없음, 갱신 안내 넣기) → 결정로그 12-03 행

## 바로 다음 할 일
1. `/clear` → `/implement I-2` (Opus/high). 시작 전 `node scripts/next-migration.mjs`로 V27 확인, `InterviewPrompts`의 개요·코드 묶음을 공통 함수로 빼는 리팩터(AC2)부터
2. 김준섭 PR #335~#339 (A 영역 이슈 대신 처리, @멘션) 리뷰

## 막힌 점 / 결정 필요
- 없음

## 주의
- SF-2(B)는 K-3d 머지로 시작 가능 → B가 정함
- K-3d 뒤 GMS 전체 seedSource 실행은 Gemini 판정 110장을 다시 판정 → `-Pcards`로만
- follow-up #332·#333 (K-3d 후속) 열림
