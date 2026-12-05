# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-05 20:50 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-3-account-notice

## 현재 기능

**WP-3 계정·고지** (#360, 로드맵 12/06~12/07, A→B 넘겨주기 12/07) · 브랜치 `feature/WP-3-account-notice` · spec `docs/specs/WP-3-account-notice.md` **APPROVED** (12-05) · Opus/high · `/implement WP-3` 진행 중 (사람 지시: 머지 전까지)

## 진행
- ✅ spec 승인 (AC1~AC28)
- ⏳ 구현 순서: V38 마이그레이션 → 초대 코드·동의(AC1~7) → 팀 위임·만료(AC12~15·25·26) → 비밀번호·모든 기기(AC17~19) → Refresh family(AC20~23) → 알림 끄기(AC27·28) → FE(AC8~11·16·24) → 문서·산출물 → /pr-review

## 바로 다음 할 일
1. `backend/src/main/resources/db/migration/V38__account_notice.sql` 작성 (spec 4절)
2. AC1 `SignupInviteTest` red부터

## 막힌 점 / 결정 필요
- 없음. 범위가 큼(AC 28개, 이틀) → 늦으면 12/08 중간 점검에서 보고

## 주의
- Python으로 파일을 쓸 때 `newline=''` 필수 (CRLF면 spotless 실패)
- 레인 wp4(WP-4)가 동시에 돈다. 마이그레이션 번호 겹치면 나중 머지가 `git mv`
- 공통·B 파일(auth·user·notification·SecurityConfig·ErrorCode·SignupView·stores/auth·router·LicensesView)을 고친다 → PR에서 @JoonseobKim 멘션
- 📥 EV-2 v2 점수(B→A) 프롬프트 개선 검토: EV-3(12/15~16)에서. GMS 키 12/09 만료
