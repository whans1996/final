# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-19 00:26 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-522-concept-detail-waitfor

## 현재 기능

**#522 FE 테스트 불안정 수정** · 브랜치 `feature/issue-522-concept-detail-waitfor` · Opus/medium

## 진행
- ✅ 12-19 UX-1 FE 전체 점검·수정 머지 (PR #547). 12-19 사용자 판단: FE는 더 손보지 않는다
- ✅ #522 `frontend/src/views/__tests__/ConceptDetailView.spec.js` F-17 AC18 글쓰기 버튼 테스트의 라우터 이동 `vi.waitFor` 두 곳에 `{ timeout: ROUTE_WAIT_MS }`(5초). 단독 실행 48건 통과
- 같은 패턴(라우터 이동 waitFor 기본 1초)이 다른 spec 10여 곳에 있으나 실패 보고가 없어 그대로 둠 (PR 본문에 적음)

## 바로 다음 할 일
1. #522 PR CI·Codex 확인 → 사용자 머지 (`Closes #522`)
2. 12/21~12/24 REL-1 (A와 공통): 리허설 2회(`node scripts/demo.mjs --demo …`, 사전 분석 ID·DEMO_PASSWORD는 A에게), 보고서(`docs/산출물/10-최종보고서.md`), 발표 자료, 산출물 06 스크린샷·07·Schema.sql 재생성, 제출 zip, GitLab push는 사람
3. A의 AU-1(#546)·NU-3 머지 뒤 develop 받기. PR #547 본문의 "A와 정할 것" 3건은 B가 더 고치지 않으니 A가 처리하거나 그대로 두기로 전달

## 막힌 점 / 결정 필요
- 배포 사이트 샘플 체험·공개 분석이 비어 있음 → A 운영(AU-1 H3 `SAMPLE_ANALYSIS_IDS`)

## 주의
- 촬영용 DB 다시 쓰기: `docker start waycode-shots-mysql` + BE `DB_URL=jdbc:mysql://127.0.0.1:3307/vibenote_shots`(shots/shots-local) `local,demo`. 끝나면 `docker rm -f`
- 과금 LLM 금지(mock). eval 내용 기록 금지. Gradle 한 번에 하나. stash pop 금지
