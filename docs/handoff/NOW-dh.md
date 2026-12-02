# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 12:11 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/T-1b-not-mine

## 현재 기능

**T-1b 면접 "내가 안 만든 부분"(`NOT_MINE`) 질문** · 브랜치 `feature/T-1b-not-mine` · spec `docs/specs/T-1b-interview-not-mine.md` **APPROVED** (12-02) · 로드맵 12/03~12/05 · Opus/high

## 진행
- ✅ T-1a PR #317 머지 (12/02, #201·#203 닫힘)
- ✅ T-1b spec 승인: AC1~AC9, V23 `analysis_interviews.owned_paths`, 새 API 없음 (`ownedPaths` 필드·`NOT_MINE` 범주), 결정로그 12-02
- ⬜ `/implement T-1b` (사용자 지시: 머지 전까지 이 세션에서 진행)

## 바로 다음 할 일
1. `node scripts/next-migration.mjs`로 V23 확인 → `V23__interview_owned_paths.sql`
2. AC1 red: `team/TeamOwnershipReaderTest` (두 팀 합집합·순서·탈퇴·ZIP) → `TeamProjectMapper.findOwnedPathsForAnalysis` + `TeamOwnershipReader`
3. AC2·AC3 `InterviewPromptsTest`, AC4 `InterviewResponseParserTest` → `InterviewPrompts.input(..., ownedPaths)`·`Input.notMineFileNos`·파서 `maxNotMine 3`
4. AC5~AC7 생성기·저장(`complete(id, questions, ownedPaths)`)·프롬프트 3개·fixture 10개 → AC8·AC9 FE `interviewFormat.js`·`InterviewTab.vue`

## 막힌 점 / 결정 필요
- 없음

## 주의
- #278 시간 기준 테스트가 pre-push에서 실패할 수 있다. 로컬 서버를 띄운 채 push하지 않는다
- 로컬 DB에 화면 점검용 회원·팀(id 3)·팀 프로젝트(id 3)가 있다 (local 프로필 DB만)
