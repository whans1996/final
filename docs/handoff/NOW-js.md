# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-18 23:10 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-1-fe-polish

## 현재 기능

**UX-1 FE 전체 점검·수정** (A 12-18 부탁, 로드맵 `UX-1` 12/18~12/20) · 브랜치 `feature/UX-1-fe-polish` · spec 없음(점검 항목 = AU-1 AC51~55·AC63 + 아래 목록) · Opus/high
- 사용자 지시(12-18): 머지 직전까지 스스로 판단해 진행, 사용자는 PR만 보고 머지

## 진행
- ✅ develop 최신(fa414925)에서 브랜치. 어제 NOW·작업로그 미커밋분은 낡아서 버림(NU-3 머지됨)
- ✅ 38개 라우트 × 1440 라이트·다크·375 촬영(스크립트: scratchpad `audit.mjs`, BE `local,demo` + Docker `waycode-shots-mysql` 3307): 콘솔 에러·실패 요청·가로 넘침 0건
- ✅ #546 댓글로 AU-1과 나눔: B = AC51~55·AC63 + 셸 헤더 검색·소식·프로젝트 화면
- ⬜ 헤더 검색(native select 2개+입력+버튼 → 한 칸, 개념 화면에서 숨김) · AC51 `■□`→아이콘·형광 · AC52 개념 목록 · AC53 카드 상세 · AC54 커뮤니티 · AC55 기타 · AC63 팀 · 소식(제목 "피드"→"소식", 타임라인 가볍게) · 프로젝트 상세 버튼 위계
- ⬜ 다시 촬영 비교 → FE 테스트 → `/pr-review` → PR (Roadmap: UX-1)

## 바로 다음 할 일
1. `frontend/src/components/shell/` 헤더 검색 컴포넌트를 찾아 한 칸 검색으로 바꾸고 `__tests__` 갱신
2. 위 ⬜를 화면 하나씩 커밋 (`feat(UX-1): ...`)

## 막힌 점 / 결정 필요
- AU-1이 먼저 머지되면 develop 받아 충돌 정리

## 주의
- BE 8080은 `DB_URL=jdbc:mysql://127.0.0.1:3307/vibenote_shots`(shots/shots-local) `local,demo`, 데모 비밀번호 `VibeDemo2026!`. 끝나면 BE 끄고 컨테이너는 멈춤만
- 과금 LLM 금지(mock). eval 내용 기록 금지. Gradle 한 번에 하나. stash pop 금지
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`
