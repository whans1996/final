# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-19 00:46 · 작업자: JoonseobKim · PC: js-home · 브랜치: develop

## 현재 기능

**없음 (대기)** · 브랜치 `develop` (커밋 안 함, 다음 작업 브랜치 첫 커밋에 이 NOW·작업로그를 올린다) · Opus/medium

## 진행
- ✅ 12-19 UX-1 FE 전체 점검·수정 머지 (PR #547, 계획 12/20보다 하루 일찍). 12-19 사용자 판단: FE는 더 손보지 않는다
- ✅ 12-19 #522 머지 (PR #548, CI ✅·Codex ✅). `frontend/src/views/__tests__/ConceptDetailView.spec.js` F-17 AC18 라우터 이동 `vi.waitFor`에 5초 제한
- 같은 패턴(라우터 이동 waitFor 기본 1초)이 다른 spec 10여 곳에 있으나 실패 보고가 없어 그대로 둠 (PR 본문에 적음)

## 바로 다음 할 일
1. (12/19 토) A의 AU-1(#546)·NU-3(PR #536) 머지 확인 → develop 받기(hook 자동). 화면 확인만, FE 수정 안 함. PR #547 본문 "A와 정할 것" 3건은 B가 더 안 고치니 A가 처리하거나 그대로 두라고 Mattermost/#546 댓글로 전달. 같이 전할 것: 배포 서버는 `deploy-1219`(PR #542 시점)라 UX-1이 없음 → 최종 태그는 AU-1 머지 뒤 develop에서 한 번(UI만 바뀌면 사전 분석은 DB에 남아 다시 안 만들어도 됨) → 백업·시연 PC 복구 다시. 06 주 스크린샷(12/18 ST-1)은 UX-1 전이라 마지막 머지 뒤 REL-1에서 재촬영
2. (12/20 일) 주간 `/progress` — `docs/진행현황.md`(마지막 12/14) 갱신. 새 브랜치 첫 커밋에 이 NOW·작업로그 변경을 같이 올린다
3. 12/21~12/24 REL-1 (A와 공통): 리허설 2회(`node scripts/demo.mjs --demo …`, 사전 분석 ID·DEMO_PASSWORD는 A O-1b 끝난 뒤 받기), 보고서(`docs/산출물/10-최종보고서.md`), 발표 자료, 산출물 06·07·Schema.sql 재생성, 제출 zip, GitLab push는 사람

## 막힌 점 / 결정 필요
- 배포 사이트 샘플 체험·공개 분석이 비어 있음 → A 운영(AU-1 H3 `SAMPLE_ANALYSIS_IDS`)
- REL-1 리허설은 A O-1b(최종 배포·사전 분석, 12/18~12/20) 뒤라 앞당길 수 없음

## 주의
- develop에 커밋 안 된 변경 2개(NOW-js.md·작업로그.md). stash pop 금지, 다음 브랜치에서 커밋
- 촬영용 DB 다시 쓰기: `docker start waycode-shots-mysql` + BE `DB_URL=jdbc:mysql://127.0.0.1:3307/vibenote_shots`(shots/shots-local) `local,demo`. 끝나면 `docker rm -f`
- 과금 LLM 금지(mock). eval 내용 기록 금지. Gradle 한 번에 하나
