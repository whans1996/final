# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 14:47 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-13a-cards-showcase

## 현재 기능

**WP-13a 카드 학습·공개 분석** · spec `docs/specs/WP-13a-cards-showcase.md` **APPROVED** · 브랜치 `feature/WP-13a-cards-showcase` · AC1~AC19 구현 끝, 화면 점검(AC20) 남음
(EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ BE AC1~AC3·AC5~AC8·AC11~AC13·AC15~AC17 (`ConceptLearningStatusTest`·`ConceptNoteControllerTest`·`ConceptCheckControllerTest`·`ConceptCheckMaskerTest`·`ShowcaseControllerTest`)
- ✅ FE AC4·AC9·AC10·AC14·AC18·AC19 (`LearningStatusBadge`·`ConceptStatusChips`·`ConceptScopeTabs`·`ConceptNoteSection`·`ConceptCheckQuiz`·`UserPublicAnalyses`·`PublicAnalysisRow`·`ShowcaseView`, 메뉴 '함께' "공개 분석"), `verify fe` 초록
- ✅ contract-checker 불일치 0, 산출물 06(SC-09·SC-10·SC-18·SC-36)·01·03(V40) 반영
- ⬜ AC20 ui-verifier: 8080 BE가 12-06 08:56에 띄운 옛 코드라 새 API 없음 → 사람이 BE 재시작 필요 (종료가 자동 모드에서 막힘)

## 바로 다음 할 일
1. 사람이 8080 BE를 끄고 `cd backend && ./gradlew bootRun --args='--spring.profiles.active=local'`로 다시 띄움(V40 적용) → ui-verifier로 `/concepts`(회원·비회원, `?scope=MINE`)·`/concepts/:id`(확인 문항·메모)·`/users/:id`·`/showcase` 375px·1440px·라이트·다크 → SC-36 등 스크린샷 `docs/산출물/screens/`
2. `/clear` 뒤 `/pr-review` (PR 본문 `Roadmap: WP-13a`, `Refs #369`, 공통 변경 @whans1996 멘션)

## 막힌 점 / 결정 필요
- BE 재시작 (위 1)

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- BE 테스트가 이 PC에서 느리다 (`common.config.*` 포함 18분, 다른 레인 Gradle과 겹침)
- 공통 변경: `ConceptMapper.xml`(`publishedSearchWhere` `c.` 별칭), `ConceptSummaryResponse` 필드 3개, `UserWithdrawalService`(+테스트), `FlywayMigrationTest`, `SecurityConfig`, CODEOWNERS, `UserProfileView.vue`, FE 메뉴 테스트(`App.spec`·`navItems.spec`)·`tailwindMigration.spec`·`navIcons.js` → PR에 @whans1996 멘션
- 테스트 순서: BE는 AC마다 red 확인, 메모(AC5~AC7)와 FE는 구현과 함께 써서 red를 따로 확인하지 않음
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
