# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-09 16:34 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-11-qa-search

## 현재 기능
WP-11 Q&A·검색 (spec `docs/specs/WP-11-qa-search.md`, APPROVED 12-09) · 브랜치 `feature/WP-11-qa-search` · PR① U6·U16·K3 마무리 중 (사용자 지시: 머지 전까지 진행)

## 진행 상태
- [x] PR① BE·FE AC1~AC17 (bbd07dd·6f89990·328af59·029520e·0214890·a576a26)
- [x] contract-checker 3건 반영 · 산출물 01·06·라이선스 목록 (1ab7b20)
- [x] reviewer: P1 없음. FE P3·문서 P2 반영 (8088ecb)
- [ ] reviewer BE 반영 (미커밋): `AnalysisMapper.xml` searchMine에 `projects.name` EXISTS + `AnalysisListSearchTest` AC1 이름 바꾼 프로젝트 · `AnalysisCodeSearchTest` 비회원 상태 코드·공유 토큰·지운 분석 404 · `CodeSearchMapper.findFiles(keyword)` SQL 선필터 · q 검사를 `CodeSearchService`로
- [ ] ui-verifier → 06 스크린샷 → `/pr-review` PR
- [ ] PR② K2 AC18~AC32

## 바로 다음 할 일
1. 백그라운드 push(pre-push) 끝나면 BE: `./gradlew test --tests "*AnalysisListSearchTest" --tests "*AnalysisCodeSearchTest" --tests "*OpenApiExportTest"` + spotlessApply → 커밋 `fix(WP-11): 리뷰 반영 BE …`
2. BE `local,demo`(DB vibenote_e2e) + FE dev → API로 회원·ZIP 분석 v1·v2 만들고 ui-verifier: `/analyses?keyword=`, `/projects/:id` 삭제·합치기, `?tab=files` 코드 검색, `?tab=changes&base=` 줄 차이 (데스크톱·모바일) → 스크린샷 `docs/산출물/screens/`
3. `/pr-review`: PR 본문 `Roadmap: WP-11 (일부)`, `Refs #366`, @JoonseobKim(SecurityConfig·ErrorCode·searchTargets·commandItems·HeaderSearch·AppHeader·AppShell·conventions)

## 막힌 점
없음

## 주의
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다
- ConfirmDialog(B 공통)는 바꾸지 않았다 (합치기 대상 없으면 안내 문구로 대신)
- PR #437(B) 리뷰 요청이 나에게 와 있음
