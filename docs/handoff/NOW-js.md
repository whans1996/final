# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-18 23:47 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-1-fe-polish

## 현재 기능

**UX-1 FE 전체 점검·수정** (A 12-18 부탁, 로드맵 `UX-1` 12/18~12/20) · 브랜치 `feature/UX-1-fe-polish` (커밋 13개, 아직 push 전) · spec 없음(AU-1 #546 AC51~55·AC63 B 몫 + 배포 점검) · Opus/high
- 사용자 지시(12-18): 머지 직전까지 스스로 판단해 진행(승인 묻지 않음), 20분마다 보고(시각·진행률·끝 예상·머지 시각). 토큰이 떨어지면 cron(매시 7·27·47분 "자동 재개 UX-1")이 이어 감

## 진행
- ✅ 헤더 검색 칸 하나(/concepts·/community 숨김) · AC51 StateIcon·형광펜 #fcf1bc/#34311d·RedPen circle 테두리 · AC52 능력단위 칩 하나·break-keep·`n / m쪽` · AC53 BE ConceptCheckService(정답 주니어 요약, ○○>3 보기 제외) + ConceptAppearances · AC54 게시판 칩·댓글 아이콘·BaseButton `danger-outline` · AC55 404·랜딩 칩·프로필 통계 선 제거·지난 챌린지 · AC63 팀 문구·회색 disabled+안내 · 피드→"소식" · 샘플 0개면 /#sample 버튼 · 프로젝트 삭제 외곽선
- ✅ `verify.mjs fe` 통과. #546에 B 몫 댓글. 배포 사이트 손님 13화면 점검(에러 0, 샘플·공개 분석 비어 있음 = A 운영 H3)
- 🔨 /pr-review: verifier(all)·reviewer 실행 중. 06에 "UX-1 바뀐 화면" 절 + `docs/산출물/screens/UX-1-*.png` 11장 스테이징(커밋 전)
- 뺀 것: 관리자 메뉴 하나로(AC55, 테스트 15개 재작성 필요, 관리자 전용), 3D 층 판 각도(NU-1 spec 값)

## 바로 다음 할 일
1. reviewer "반드시 수정" 반영 → `docs(UX-1): 06 바뀐 화면 사진` 커밋 → `git push -u origin feature/UX-1-fe-polish`
2. `.harness/pr-UX-1.md`(Roadmap: UX-1, 공통·A 파일 이유 + @whans1996) → `node scripts/roadmap.mjs --check-body` → `gh pr create --base develop --title "feat(UX-1): FE 점검·수정 (헤더 검색·기호·커뮤니티·카드·팀·소식)"`
3. `node scripts/pr-screens.mjs UX-1` 출력을 PR 본문 스크린샷에 → `node scripts/codex-review.mjs <PR> --request --wait --status`(background) 루프

## 막힌 점 / 결정 필요
- A도 12-18 밤 UI 수정 중(Mattermost 23:32). AU-1 FE와 겹치면 develop 받아 충돌 정리

## 주의
- BE 8080 = `DB_URL=jdbc:mysql://127.0.0.1:3307/vibenote_shots`(shots/shots-local) `local,demo`, 데모 비밀번호 `VibeDemo2026!`(sprout, 관리자 challenge@). 끝나면 BE 끄고 컨테이너는 stop만
- 배포 사이트는 손님으로만, AI 부르는 동작 금지. 과금 LLM 금지. eval 내용 기록 금지. Gradle 한 번에 하나. stash pop 금지
- 커밋은 scratchpad `commit.sh`(prettier 후 커밋) 또는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`
