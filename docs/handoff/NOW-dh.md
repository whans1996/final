# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-06 01:47 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-8-job

## 현재 기능

**WP-8 직무** (#362) · 브랜치 `feature/WP-8-job` · spec `docs/specs/WP-8-job.md` **APPROVED** (12-05) · 로드맵 12/06 · Opus/high

## 진행
- ✅ AC1~AC26 구현, `verify.mjs all` 통과, contract-checker·reviewer 반영(b76f050), ui-verifier 통과, 스크린샷·06 (ee2409f)
- ✅ 결정 2건(12-06 사용자 권장안): 고용24 검색 링크 유지, "내 정보에서 고르기" 유지 → spec 9절·결정로그·`.harness/pr-WP-8.md` 반영 (미커밋)
- ⏳ `git push -u origin feature/WP-8-job` pre-push 전체 검증 중 (`.harness/wp8-push.log`)
- 사람: 고용24 채용정보 키 발급 완료(12-05 승인). `~/.vibenote/.env`에 직접 넣는 중

## 바로 다음 할 일
1. push 성공 확인 → 미커밋 결정 기록 커밋 `docs(WP-8): 결정 2건 (고용24 검색 링크·내 정보에서 고르기 유지)` → push
2. `gh pr create --base develop --title "feat(WP-8): 직무 — 희망 직무·역량 지도·직무 강조·팀 분포·고용24 공채속보" --body-file .harness/pr-WP-8.md` → `node scripts/pr-screens.mjs`로 스크린샷 절 → `gh pr edit`
3. `node scripts/codex-review.mjs <번호> --request --wait --status` (run_in_background) 루프 → COMPLETE면 완료 표시 커밋(spec DONE, 로드맵·04·05 WP-8 끝 12/06)

## 막힌 점 / 결정 필요
- 사람: 키 넣은 뒤 BE 재기동 → 대시보드 "채용공고" 펼쳐 실제 공채 확인 → spec 체크리스트 해당 칸 [x]

## 주의
- 키 값은 저장소·커밋·PR·이슈·NOW에 절대 적지 않는다 (저장소 public). 앱은 채용정보 키(`WORK24_RECRUIT_AUTH_KEY`)만 읽고 공통코드 키는 쓰지 않는다
- 테스트는 `app.work24.recruit-auth-key=`로 고용24를 부르지 않는다 (IntegrationTestBase)
- 공통 파일 → PR에서 @JoonseobKim. 레인 wp4(WP-4) 동시 진행
