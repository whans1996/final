# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 16:51 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-27b-level-rubric

## 현재 기능

**F-27b v2 프롬프트** (수준 기준표·학습 필드·퀴즈 정답 유일 점검·수준별 mock) · 브랜치 `feature/F-27b-level-rubric` · spec `docs/specs/F-27b-level-rubric.md` **APPROVED (12-01)** · 로드맵 12/02~12/04, 넘겨주기 A→B 12/04

## 진행
- ✅ F-26b 후속 PR #307 머지(12/01 16:38 KST, 로드맵 날짜와 같아 재조정 없음)
- ✅ spec 초안 AC1~AC14. 사용자 선택 4건: 퀴즈 프롬프트 보강 + `quiz_check` 2차 점검 호출 / 흔한 오해를 퀴즈 입력에 / 수준별 mock은 DS-02-01 GMS 실호출 출력 다듬기 / 두 필드 파일 탭 표시
- ✅ spec 승인 커밋에 함께: 로드맵·WBS F-27b 행 설명, 기획서 F-27b 행, 결정로그 "F-27b 범위" 행

## 바로 다음 할 일
1. `/clear` 뒤 새 세션 `/implement F-27b` (Opus/high)
2. 구현 순서 제안: `node scripts/next-migration.mjs`(V21 확인) → AC1·AC2 `PromptTemplatesTest`(`prompts/_levels/*.md`, `{{levelGuide}}` 자동 주입) → AC3~AC6 파일 필드 → AC7~AC12 퀴즈·`QUIZ_CHECK` → AC13·AC14 mock(fixture는 사람에게 `prompt-evaluator` DS-02-01 실행 요청)

## 막힌 점 / 결정 필요
- 없음 (spec 9절 비어 있음)

## 주의
- fixture용 GMS 실호출은 사용자 승인(12-01)을 받았지만 실행은 `prompt-evaluator`로만, dev(DS-02-01)만. eval 금지
- 평가 러너 `LevelJudge` 입력은 바꾸지 않는다(기준선 비교용, AC11)
- 이번 주 A 항목 6개(F-27b·E-2·T-1·I-1b·I-2·K-2). 12/08 중간 점검
- 로컬 DB에 점검용 분석 25·26·27과 임시 회원이 남아 있음
