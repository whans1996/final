# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 06:13 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/NT-1-header-notifications

## 현재 기능

**NT-1 헤더 알림 기반 + 소셜 이벤트** `docs/specs/NT-1-header-notifications.md` (APPROVED 11-29, /implement 마무리 중) · 브랜치 `feature/NT-1-header-notifications` · 로드맵 NT-1 (11/28~12/02, 12/02 B→A 넘겨주기)

## 진행

- ✅ BE AC1~AC12 커밋 842b2b9 (전체 BE 테스트 통과, openapi.json 포함) · FE AC13~AC16 커밋 (verify fe 통과) · CODEOWNERS 알림 경로 1544317 · push 완료
- ✅ contract-checker 불일치 0 (actor null 표현은 기존 #259와 같은 사안)
- 🟡 ui-verifier: 데스크톱 라이트 통과(9+ 배지·20개·더 보기 23개·Esc·이동 후 22개). 지적: 목록 불릿 → `NotificationBell.vue` ul `list-none p-0` 수정(미커밋). 다크·모바일 재점검 중
- 미커밋: NotificationBell.vue 불릿 수정, 산출물 01 요구사항 NT-1 행, 06 화면설계서 2-1절(알림 드롭다운 + 스크린샷 표), screens/NT-1-dropdown-*.png
- 로컬 점검용 회원 `nt1-ui@local.test`·`nt1-actor@local.test`(비번 vibe1234, 로컬 DB만)

## 바로 다음 할 일

1. ui-verifier 다크·모바일 결과 반영 → 스크린샷 3장 확인 → `fix(NT-1): 알림 목록 불릿 제거, 산출물 01·06 반영` 커밋·push
2. spec 체크리스트 contract-checker·ui-verifier·산출물 체크 → `/pr-review` (PR 본문 "공통 코드 변경"에 @whans1996: ChallengeProgressService·ChallengeParticipantMapper.xml(A), UserWithdrawalService·IntegrationTestBase·ErrorCode·AppShell·AppHeader 주석·CODEOWNERS(공통))
3. 로컬 bootRun·npm run dev 백그라운드 실행 중 → 끝나면 종료

## 막힌 점 / 결정 필요
- 없음. BE/FE는 한 PR로 낸다(둘 다 완료). GMS 키 만료 12/09 18:00

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다.**
- 12/02 넘겨주기: A NT-2는 `NotificationType` 상수 + `NotificationService.notify(...)` 한 줄 (spec 3절)
