# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-19 00:15 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-1-fe-polish

## 현재 기능

**UX-1 FE 전체 점검·수정 — 머지 대기** · PR #547 (`feature/UX-1-fe-polish` → develop) · CI 전부 ✅(E2E 스모크 포함) · Codex ✅ 79d86bf (지적 없음, 재리뷰 1회) · Opus/high

## 진행
- ✅ 헤더 검색 칸 하나·목록(`/concepts`·`/community`) 숨김(회원·비회원) · AC51 StateIcon·형광펜 연하게·RedPen 테두리 · AC52 능력단위 하나·쪽 · AC53 확인 문항 정답 원문(BE `answerText`·FE `checkAnswerText`)·근거 위치 목록 · AC54 게시판 칩·댓글 아이콘·`danger-outline` · AC55 404·랜딩 칩·프로필 통계·지난 챌린지 · AC63 팀 문구·꺼진 버튼 회색+안내 · 피드→소식 · 샘플 0개 /#sample 버튼 · 프로젝트 삭제 외곽선
- ✅ verify all(BE 커버리지 95.3%), reviewer 반드시 2·권장 7 반영, 06 UX-1 사진 11장·spec 이후 변경 메모·결정로그 2행, 로드맵·04·05 UX-1 완료(12/19)
- 뺀 것(PR 본문): 관리자 메뉴 하나로(AC55), 3D 층 판 각도, A 영역 남은 ■□(TodayReviewView·answerState·JobBadge), 확인 문항 오답 문체 맞추기(API 변경 필요)

## 바로 다음 할 일
1. 사용자가 GitHub에서 PR #547 머지 (develop이 그사이 바뀌었으면 먼저 `git merge origin/develop` → push → CI 확인)
2. 머지 뒤 BE 끄기(8080 bootRun), `docker stop waycode-shots-mysql`, develop으로 `git switch develop && git pull`
3. 12/21~ REL-1 (리허설 2회·보고서·발표 자료·제출 zip). AU-1(A)이 머지되면 바뀐 화면 다시 점검

## 막힌 점 / 결정 필요
- 없음. A의 AU-1이 이 PR보다 늦게 머지되면 A가 충돌 정리(겹치는 파일은 결정로그·로드맵 행뿐)

## 주의
- BE 8080 = `DB_URL=jdbc:mysql://127.0.0.1:3307/vibenote_shots`(shots/shots-local) `local,demo`. 끝나면 BE 끄고 컨테이너는 stop만
- 배포 사이트는 손님으로만, AI 부르는 동작 금지. 과금 LLM 금지. eval 내용 기록 금지. Gradle 한 번에 하나. stash pop 금지
