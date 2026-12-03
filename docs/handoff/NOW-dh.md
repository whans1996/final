# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-03 17:12 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-28a-ai-usage-progress

## 현재 기능

**F-28a AI 하루 한도·남은 횟수·분석 단계별 진행 표시** · 브랜치 `feature/F-28a-ai-usage-progress` (push됨) · spec **APPROVED** (김동환 12-03) `docs/specs/F-28a-ai-usage-progress.md`

## 진행
- ✅ I-2 PR #342 머지(12/03 16:57 KST, 완료 표시 날짜와 같아 재조정 없음)
- ✅ F-28a spec 초안 AC1~AC13 (한도 API `GET /api/users/me/ai-usage`, 면접 피드백 10회 `INTERVIEW_002`, 시연 계정 `ai-limits.exempt-emails`, 상태 응답 `overviewReady·selectedFileCount·explainedFileCount`, 상세 `indexedFileCount·droppedFileCount`, FE 단계 목록·개요 미리 보기·남은 횟수·대시보드 패널). 마이그레이션 없음
- ✅ 12-03 사용자 결정: F-28 → F-28a(12/04~12/07)·F-28b(12/08~12/09 선별 밖 파일·요청 시 설명), 피드백은 답 행 FAILED 제외, 오답 해설 20은 설정만(F-31)
- ✅ spec 승인 커밋에 함께 반영: 로드맵 F-28a·F-28b 행, WBS·간트, 기획서 6절 F-28 행, 결정로그 12-03 행, I-1b spec 범위 밖 줄

## 바로 다음 할 일
1. `/clear` 뒤 새 세션 Opus/high `/implement F-28a`: AC1 `analysis/usage/AiUsageControllerTest`부터 red (BE 먼저 AC1~AC7, 그다음 FE AC8~AC13)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 로컬 BE(8080)·FE(5173)는 아직 I-2 브랜치 코드로 떠 있을 수 있음 → 구현 전에 다시 띄운다
- 면접 답 submit·retry는 회원 행 잠금(`lockActiveMember`) → 분석 잠금 순서로 바꾼다 (AC5)
