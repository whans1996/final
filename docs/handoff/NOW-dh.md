# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-05 23:44 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-8-job

## 현재 기능

**WP-8 직무** (#362) · 브랜치 `feature/WP-8-job` · spec `docs/specs/WP-8-job.md` **APPROVED** (12-05, `/implement WP-8 머지전까지` 지시) · 로드맵 12/06 · Opus/high

## 진행
- ✅ spec 승인 커밋 (결정로그·기획서·로드맵·확장계획 같이)
- ⏳ 이번 세션 목표: AC1~AC26 전부 → PR → CI·Codex COMPLETE (머지는 사람)

## 바로 다음 할 일
1. 첫 커밋: `data/datasets.json` DS-11(runtime)·`docs/산출물/09-데이터셋.md`, `V39__desired_job.sql`, `backend/src/main/resources/ncs/job-roles.json`
2. AC1 `job/JobControllerTest` red → `GET /api/jobs` (공개 GET, `PUBLIC_GET_PATHS`)

## 막힌 점 / 결정 필요
- 사람: `~/.vibenote/.env`에 `WORK24_RECRUIT_AUTH_KEY` 넣고 로컬에서 공채속보 확인 (키는 채팅·커밋 금지)

## 주의
- Python으로 파일을 쓸 때 `newline=''` 필수
- 레인 wp4(WP-4) 동시 진행 중. WP-8 FE가 분석 워크스페이스 개요·개념·파일 탭을 고쳐 겹칠 수 있다
- 공통 파일(MySettingsView·PUBLIC_GET_PATHS·ErrorCode) → PR에서 @JoonseobKim 멘션
- WP-8 FE는 v2 토큰·WP-12a 부품으로 (handoff #389·#392)
