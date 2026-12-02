# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 14:12 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/I-1b-interview-feedback

## 현재 기능

**I-1b 면접 답변 AI 피드백 (프로젝트 기준)** · 브랜치 `feature/I-1b-interview-feedback` · spec `docs/specs/I-1b-interview-feedback.md` **APPROVED** (12-02) · 로드맵 I-1b 12/02~12/08 · Opus/high

## 진행
- ✅ #319 하네스 PR #320 머지(12/02 13:54), K-2a 작업 공간에 develop 병합·push(`65f8fc77`, NOW 충돌은 K-2a 쪽 유지)
- ✅ I-1b spec 초안: AC1~AC17 (BE 답·피드백 생성 AC1~AC11, FE 답·피드백·다시 만들기 경고·복습 사유 AC12~AC15, 면접 준비 메뉴·프로젝트별 화면 AC16·AC17)
- ✅ spec 승인(12-02). 사용자 결정 4개 → 결정로그 12-02: 메뉴 + 프로젝트별 면접 화면(InterviewTab 재사용), 비동기 + 폴링, 자동 복습 추가 사유 INTERVIEW, 다시 만들기 때 답 함께 삭제 + 미리 알림

## 바로 다음 할 일
1. `/clear` → Opus/high → `/implement I-1b` (아래 2번 순서)
2. 구현 순서: `node scripts/next-migration.mjs`(K-2a도 V24 예정, 먼저 머지된 쪽 다음 번호) → `V24__interview_answers.sql` → 단위 테스트 먼저 `InterviewFeedbackPromptsTest`(AC2)·`InterviewFeedbackParserTest`(AC3) → `ReviewPlanService.addWrongAnswers`를 사유 받는 `addAutoPlans`로 일반화

## 막힌 점 / 결정 필요
- 없음

## 주의
- K-2a는 `.claude/worktrees/k2a`에서 따로 진행 중 (다음: 사람이 `~/.vibenote/.env`에 `DATA_GO_KR_SERVICE_KEY` 추가 → `/implement K-2a`). 마이그레이션 번호가 겹칠 수 있다
- 8080·5173은 T-1a 때 띄운 옛 서버(종료 권한 거부, 사람이 끈다)
- #278 시간 기준 테스트가 pre-push에서 실패할 수 있다
