# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 17:16 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-13b-social-settings

## 현재 기능

**WP-13b 소셜·설정** · spec `docs/specs/WP-13b-social-settings.md` **APPROVED** (김준섭 12-06) · 브랜치 `feature/WP-13b-social-settings` (develop 3965c2c 기준, 아직 커밋 없음) · AC1~AC26
(WP-13a는 PR #400 12/06 16:51 머지·DONE. EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ 근거 수집 (확장계획 2부 J1·J3·J4·J7·A2·U17, #394 본문, 기존 알림·댓글·회원 API)
- ✅ 사용자 결정 4개(모두 추천안): PR 하나·A2 맨 뒤 / J1 ``` 블록만 Shiki / J7 1단계·자리표시·REPLY 알림 / J4 팔로잉의 팔로잉 → 팔로워 순 `/people`
- ✅ spec 승인 (김준섭 12-06), 결정로그 12-06 행
- 필수 = AC1~AC6 (#394 가입·설정 화면, FE만·새 API 없음). 나머지 나중

## 바로 다음 할 일
1. ✅ spec 승인·커밋·push 끝
2. `/clear` → `/implement WP-13b`: 필수 AC1(`components/common/PasswordInput.vue` + `SignupView.spec.js` U17) → AC2~AC6(`components/settings/*Section.vue`, `MySettingsView.vue`, `LandingFooter.vue`) → J7 V42(`next-migration.mjs`로 번호 확인, WP-4가 V41) → J1 → J3 → J4 → AC20·AC21 → A2(V43) 맨 뒤

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- BE 테스트가 이 PC에서 느리다 (`common.config.*` 포함 18분)
- 페이지는 1부터(`PageQuery`, size 최대 100), 관리자 403은 `AUTH_403`
- 새 FE 파일은 CODEOWNERS에 B로 더한다 (WP-13a CI 실패 교훈). 공통 파일 변경 시 PR에 @whans1996 멘션
- 레인 `final-v1` 작업 트리가 detached·포트 미등록으로 남아 동시 세션 2/2를 차지함 (사람 확인 대기)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
