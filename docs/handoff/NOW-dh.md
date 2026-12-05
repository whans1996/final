# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-05 21:11 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-3-account-notice

## 현재 기능

**WP-3 계정·고지** (#360, 로드맵 12/06~12/07, A→B 넘겨주기 12/07) · 브랜치 `feature/WP-3-account-notice` · spec `docs/specs/WP-3-account-notice.md` **APPROVED** (12-05) · Opus/high · `/implement WP-3` 진행 중 (사람 지시: 머지 전까지)

## 진행
- ✅ spec 승인 (AC1~AC28)
- ✅ BE 451cedf: V38, 초대 코드·동의(AC1~6), 팀장 위임·코드 만료(AC12~15·25·26), 비밀번호·모든 기기(AC17~19), Refresh family(AC20~23), 알림 끄기(AC27·28). BE 전체 2451개 통과
- ⏳ AC7 `deploy/admin.sh invite` + `scripts/test/deploy-admin.test.mjs`
- ⏳ FE: SignupView 칸(AC8)·TermsView(AC9)·분석 요청 고지(AC10)·LicensesView(AC11)·TeamDetailView 위임/만료(AC16·26)·auth store 재시도(AC24)·API 함수

## 바로 다음 할 일
1. `deploy/admin.sh`에 `invite create|list|revoke` (Java `SignupInviteCodes`와 같은 글자·정규화·SHA-256, 숫자 인자 검사) + node 테스트
2. FE `src/api/auth.js` fetchSignupOptions·changePassword·logoutAll, `api/teams.js` transferOwner, `api/users.js` 알림 설정 → 화면

## 막힌 점 / 결정 필요
- 없음

## 주의
- Python으로 파일을 쓸 때 `newline=''` 필수 (CRLF면 spotless 실패)
- 레인 wp4(WP-4)가 동시에 돈다. V38 겹치면 나중 머지가 `git mv`
- 공통·B 파일(auth·user·notification·SecurityConfig·ErrorCode·V38·SignupView·stores/auth·router·LicensesView)을 고친다 → PR에서 @JoonseobKim 멘션
- AC19 비밀번호 요청 한도는 인증 필터 뒤에서 센다 (토큰 있는 요청만)
- 📥 EV-2 v2 점수(B→A) 프롬프트 개선 검토: EV-3(12/15~16)에서. GMS 키 12/09 만료
