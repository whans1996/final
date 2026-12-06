# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 16:23 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-13a-cards-showcase

## 현재 기능

**WP-13a 카드 학습·공개 분석** · spec `docs/specs/WP-13a-cards-showcase.md` **APPROVED** · 브랜치 `feature/WP-13a-cards-showcase` · AC1~AC20 끝, `/pr-review` 중 (reviewer 권장 3건 반영 중, 커밋 전)
(EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ BE AC1~AC3·AC5~AC8·AC11~AC13·AC15~AC17 (`ConceptLearningStatusTest`·`ConceptNoteControllerTest`·`ConceptCheckControllerTest`·`ConceptCheckMaskerTest`·`ShowcaseControllerTest`)
- ✅ FE AC4·AC9·AC10·AC14·AC18·AC19, `verify fe` 초록
- ✅ contract-checker 불일치 0, 산출물 06·01·03 반영
- ✅ AC20 ui-verifier 문제 0건 (375·1440·라이트·다크, 새 코드 BE를 8090·FE 5180에 따로 띄워 점검). 스크린샷 `screens/SC-09-wp13a.png`·`SC-10-wp13a.png`·`SC-36.png`를 06에 넣음

## 바로 다음 할 일
1. 미커밋 reviewer 권장 3건: `ConceptNoteSection.vue`(조회 실패 "다시 시도" `retry-note`, 삭제 실패 `removeError` 분리, spec 2개 추가·통과), `ConceptMapper.xml` `countPublished`(status·mine일 때만 조인), 새 `common/mybatis/LikeEscape`+`LikeEscapeTest`(옛 `ConceptServiceTest`·`PostServiceTest` 삭제, 4개 Service가 사용) → `node scripts/verify.mjs be --fix` 통과 확인 뒤 `fix(WP-13a): reviewer 권장 반영` 커밋·push
2. `.harness/pr-WP-13a.md`(초안 완성, SCREENS_PLACEHOLDER는 `node scripts/pr-screens.mjs SC-09 SC-10 SC-36` 출력으로 교체) → 사용자 확인 뒤 `gh pr create --base develop --title "feat(WP-13a): 카드 학습 상태·내 메모·확인 문항·공개 분석"` → Codex 루프
## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- BE 테스트가 이 PC에서 느리다 (`common.config.*` 포함 18분, 다른 레인 Gradle과 겹침)
- 공통 변경: `ConceptMapper.xml`(`publishedSearchWhere` `c.` 별칭), `ConceptSummaryResponse` 필드 3개, `UserWithdrawalService`(+테스트), `FlywayMigrationTest`, `SecurityConfig`, CODEOWNERS, `UserProfileView.vue`, FE 메뉴 테스트(`App.spec`·`navItems.spec`)·`tailwindMigration.spec`·`navIcons.js` → PR에 @whans1996 멘션
- 테스트 순서: BE는 AC마다 red 확인, 메모(AC5~AC7)와 FE는 구현과 함께 써서 red를 따로 확인하지 않음
- 로컬 DB에 ui-verifier 테스트 계정(id 28) 남음. 공개 분석 0건이라 SC-36은 빈 상태로 찍힘(ST-1 재촬영)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
