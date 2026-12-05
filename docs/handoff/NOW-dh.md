# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-06 00:54 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-8-job

## 현재 기능

**WP-8 직무** (#362) · 브랜치 `feature/WP-8-job` · spec `docs/specs/WP-8-job.md` **APPROVED** (12-05) · 로드맵 12/06 · Opus/high

## 진행
- ✅ AC1~AC26 구현 완료: BE `job` 패키지(직무 목록·희망 직무 V39·역량 지도·추천·job-focus·팀 jobs·공채속보 `Work24Client`), FE `components/job/*`·대시보드·분석 상세·설정·팀 프로젝트, demo 시드 AC20
- ✅ 산출물 01·03·06·09, CODEOWNERS(job A), openapi.json
- ⏳ 마무리: `verify.mjs all` → contract-checker → ui-verifier(데스크톱·375px) → /pr-review(reviewer) → PR → Codex 루프 (머지 전까지)

## 바로 다음 할 일
1. `node scripts/verify.mjs all` 실패 없으면 contract-checker(spec 4절 ↔ openapi.json ↔ `frontend/src/api/jobs.js`·`users.js`·`teams.js`)
2. BE local + FE dev로 ui-verifier: `/dashboard`(직무 역량 지도), `/me/settings`(희망 직무), `/analyses/{id}`(직무 강조), 팀 프로젝트(직무 분포)
3. /pr-review → PR 본문 `Roadmap: WP-8`, `Closes #362`, @JoonseobKim(SecurityConfig·MySettingsView·users.js·UserMapper·UpdateProfileRequest·IntegrationTestBase)

## 막힌 점 / 결정 필요
- 사람: `~/.vibenote/.env`에 `WORK24_RECRUIT_AUTH_KEY` 넣고 로컬 확인 (키는 채팅·커밋 금지)
- 사람 확인: 고용24 저작권정책 "세부화면 링크는 사전 허락" 조항 → 검색 딥링크(AC16) 유지 여부, FE가 더한 AC23 "내 정보에서 고르기" 링크 (spec 9절)

## 주의
- 같은 테스트 트랜잭션에서 같은 MyBatis 조회를 두 번 하면 세션 캐시가 돈다 (JobMapApiTest AC6은 회원을 나눔)
- 테스트는 `app.work24.recruit-auth-key=`로 고용24를 부르지 않는다 (IntegrationTestBase)
- 레인 wp4(WP-4) 동시 진행. 공통 파일 → PR에서 @JoonseobKim
