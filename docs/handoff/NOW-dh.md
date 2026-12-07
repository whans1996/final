# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 14:57 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-10-team-status

## 현재 기능

**WP-10 팀 현황** (12/08 계획, 12/07 앞당김) · 브랜치 `feature/WP-10-team-status` · spec `docs/specs/WP-10-team-status.md` **APPROVED** · #363·#395 흡수

## 진행
- ✅ AC1~AC28, verify all, reviewer(반드시 0·권장 반영 b502bc45), contract-checker, ui-verifier, 산출물
- ✅ **PR #421**: develop(WP-7b #418) 합침 0a811565 (V46 → **V49**). **Codex ✅ 0a81156** (b502bc4 P2 3건 → #422 이관)
- ✅ 완료 표시(spec DONE, 로드맵·WBS·간트 WP-10 12/07, WP-9 12/08~12/09로 당김), 로컬 DB V49 정리(백업 `flyway_schema_history_bak_1207`, `local,demo`)

## 바로 다음 할 일
1. `gh pr checks 421` Backend 초록 확인 → 사람이 GitHub에서 머지 (`Closes #363 #395`는 close-issues 워크플로)
2. 머지 뒤 `/clear` → `/pickup` → WP-9 면접·자소서 `/spec WP-9` (12/08~12/09)
3. WP-4 레인(`feature/WP-4-analysis-request-pr2`, V46·V47): develop 합칠 때 `node scripts/next-migration.mjs`로 V50 이후 `git mv`
- #422 (Codex P2 3건) 기능 사이에 `feature/issue-422-…`

## 막힌 점 / 결정 필요
- 7일 넘은 이슈 제안: #121 → WP-5 흡수, #251 → ST-1, #266 → wontfix (사람 확인)

## 주의
- 팀 테스트는 `@Transactional`이라 jdbc로 바꾼 뒤 같은 GET을 다시 하면 MyBatis 세션 캐시가 앞 결과를 준다 → 서비스로 바꾸거나 `SqlSessionTemplate.clearCache()`
- 새 FE 파일은 `tailwindMigration.spec.js` 배열·개수(170)에. 레인 wp-4 폴더로 cd 금지
- 로컬 DB를 BE 접속으로 고칠 때: scratchpad `run-sql.sh`처럼 Flyway 끄고 `spring.sql.init` + CHECK 가드 (`.env`는 열지 않음)
