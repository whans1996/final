# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-06 00:15 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-8-job

## 현재 기능

**WP-8 직무** (#362) · 브랜치 `feature/WP-8-job` · spec `docs/specs/WP-8-job.md` **APPROVED** (12-05) · 로드맵 12/06 · Opus/high

## 진행
- ✅ BE AC1~AC13: `job` 패키지(JobRole·JobRoles·`ncs/job-roles.json`·JobMapper), V39 `users.desired_job`, `GET /api/jobs`, PATCH me `desiredJob`, `job-map`, `job-recommendations`, `analyses/{id}/job-focus`. DS-11·09 데이터셋 등록
- ⏳ FE AC21~AC26: 서브에이전트가 같은 작업 트리에서 작성 중(미커밋, frontend/만)
- 다음: AC14·AC15 팀 `jobs`·`members[].desiredJob`, AC17~AC19 공채속보(`Work24Client`), AC20 demo 시드

## 바로 다음 할 일
1. `TeamProjectService.detail`에 `jobs`(JobConceptService: 기준 분석 HIDDEN 제외 → `JobMapper.findAnalysisConceptLinks`)·`TeamMember.desiredJob`(TeamMapper.findMembers `u.desired_job`) → `team/TeamProjectJobsApiTest` AC14·AC15
2. `job/Work24Client`(RestClient, `https://www.work24.go.kr/cm/openApi/call/wk/callOpenApiSvcInfo210L21.do?authKey&callTp=L&returnType=XML&startPage=1&display=100&jobsCd=024`, 에러는 HTTP 200 + `<GO24><error>`) + `JobPostingService` 캐시 → `JobPostingApiTest`(MockRestServiceServer)

## 막힌 점 / 결정 필요
- 사람: `~/.vibenote/.env`에 `WORK24_RECRUIT_AUTH_KEY` 넣고 로컬 확인 (키는 채팅·커밋 금지)
- 사람 확인: 고용24 저작권정책 "세부화면 링크는 사전 허락" 조항 → 검색 딥링크(AC16) 유지 여부 (PR 본문에 적음)

## 주의
- 같은 테스트 트랜잭션에서 같은 MyBatis 조회를 두 번 하면 세션 캐시가 돈다 (JobMapApiTest AC6은 회원을 나눔)
- 레인 wp4(WP-4) 동시 진행. 공통 파일(MySettingsView·SecurityConfig·UserMapper) → PR에서 @JoonseobKim
