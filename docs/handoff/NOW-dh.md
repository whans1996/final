# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-05 21:28 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-3-account-notice

## 현재 기능

**WP-3 계정·고지** (#360, 로드맵 12/06~12/07, A→B 넘겨주기 12/07) · 브랜치 `feature/WP-3-account-notice` · spec `docs/specs/WP-3-account-notice.md` **APPROVED** (12-05) · Opus/high · `/implement WP-3` 진행 중 (사람 지시: 머지 전까지)

## 진행
- ✅ BE 451cedf (AC1~6·12~15·17~23·25~28), AC7 admin.sh 980b7b3, develop(UV-1) 합침
- ✅ FE 3a37909: 가입 칸(AC8)·/terms(AC9)·고지 문구(AC10)·라이선스 절(AC11)·팀장 넘기기/떠나기/만료(AC16·26)·재발급 재시도(AC24). FE 전체 통과
- ✅ 문서 cfd458a: 에러 코드 표·F-20a 메모·기획서 F-20 상한·산출물 01·03·06(SC-34)·07·Schema.sql
- ⏳ contract-checker·ui-verifier·reviewer → B handoff 이슈 → `/pr-review`

## 바로 다음 할 일
1. contract-checker(WP-3 spec 3절 ↔ openapi.json ↔ `frontend/src/api/{auth,teams,users}.js`)
2. ui-verifier: `/signup`·`/terms`·`/teams/:id`·`/licenses` 데스크톱·모바일 (BE local은 초대 코드 꺼짐)
3. reviewer → 반영 → B `handoff` 이슈(spec 5.2: 가입 다듬기·U17, 설정 화면 비밀번호 변경·모든 기기 로그아웃·알림 끄기, 탈퇴 확인 문구, 랜딩 푸터 `/terms` 링크)
4. PR: `Roadmap: WP-3`, `Closes #360`, @JoonseobKim 멘션, CI·Codex COMPLETE 뒤 완료 표시 커밋. 머지는 사람

## 막힌 점 / 결정 필요
- 없음

## 주의
- Python으로 파일을 쓸 때 `newline=''` 필수 (CRLF면 spotless 실패)
- UV-1이 글꼴 패키지를 더해 이 PC는 `npm install`을 다시 했다 (레인 wp4도 같은 node_modules)
- 공통·B 파일(auth·user·notification·SecurityConfig·ErrorCode·V38·SignupView·stores/auth·router·LicensesView)을 고친다 → PR에서 @JoonseobKim 멘션
- AC19 비밀번호 요청 한도는 인증 필터 뒤에서 센다 (토큰 있는 요청만)
- 📥 EV-2 v2 점수(B→A) 프롬프트 개선 검토: EV-3(12/15~16)에서. GMS 키 12/09 만료
