# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-03 23:40 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-28b-unselected-file-explain

## 현재 기능

**F-28b 선별 밖 파일 목록·요청 시 파일 설명** · 브랜치 `feature/F-28b-unselected-file-explain` · spec `docs/specs/F-28b-unselected-file-explain.md` APPROVED (12-03) · 로드맵 12/04~12/05, 트랙 2

## 진행
- ✅ spec 승인 커밋 `8e41d58` (사용자가 "머지 전까지 실행" 지시: implement → pr-review → PR 열기까지)
- ✅ BE AC1~AC10: V30 `explain_status·explain_requested_at`, `GET files?selected=false`, 파일 상세 선별 밖 허용, `POST …/files/{fileId}/explanation`(FileExplainRequestService·Launcher·Job·전용 실행기), `AiLimitKind.FILE_EXPLANATION` 20, 재시작 복구. 테스트 60개 green (`FileExplainRequestApiTest`·`FileExplainJobTest`·`FileExplainLauncherTest` 외)
- ✅ FE AC11~AC14: `UnselectedFileList.vue`·`FileExplainRequest.vue`, `AnalysisFilesTab`(mine·unselectedCount), 레이어 라벨 test·migration·doc, 사용량 패널 "파일 설명". verify fe 통과(1,734개)
- 문서: conventions `ANALYSIS_009~011`, ERD V30, 요구사항 F-28b 행·NF-07, 화면설계서 SC-07·SC-04, spec 3.1(실행기 상수)

## 바로 다음 할 일
1. BE·FE 커밋 → push → contract-checker → ui-verifier(SC-07 파일 탭 펼침·요청 전/중/후, SC-04, 1280·375, 다크)
2. `/pr-review F-28b` (reviewer·PR 본문 `Roadmap: F-28b`, 머지는 사람)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 12/08 중간 점검, 12/09에 W-1·O-1·V-3·AM-1·HP-6 시작. GMS 키 12/09 18:00 만료
- 공통 파일 변경(ErrorCode·conventions.md) → PR에서 @JoonseobKim 멘션
