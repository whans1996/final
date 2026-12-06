# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 14:28 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-13a-cards-showcase

## 현재 기능

**WP-13a 카드 학습·공개 분석** · spec `docs/specs/WP-13a-cards-showcase.md` **APPROVED** · 브랜치 `feature/WP-13a-cards-showcase` · BE 끝, FE 시작
(EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ BE AC1~AC3·AC8 학습 상태·`status`·`scope` (`ConceptLearningStatusTest`)
- ✅ BE AC5~AC7 메모 `V40__concept_notes.sql`, `concept/note/` (`ConceptNoteControllerTest`), 탈퇴 시 삭제
- ✅ BE AC11~AC13 확인 문항 `concept/check/` (`ConceptCheckControllerTest`·`ConceptCheckMaskerTest`)
- ✅ BE AC15~AC17 공개 분석 목록 `showcase/` (`ShowcaseControllerTest`), `SecurityConfig` 공개 경로 2개, CODEOWNERS
- ⬜ FE 전부 (AC4·AC9·AC10·AC14·AC18·AC19), 산출물 06·01·03, contract-checker·ui-verifier

## 바로 다음 할 일
1. FE AC4: `src/api/concepts.js` `fetchConcepts`에 `status`·`scope` → `components/concept/LearningStatusBadge.vue`(+spec) → `ConceptCard.vue` 이름 옆 배지 → `ConceptStatusChips.vue` → `ConceptListView.vue` 쿼리 `status` (+ `ConceptListView.spec.js` "WP-13a AC4"), `ConceptDetailView.vue` 제목 옆 배지
2. AC10 내 카드 탭(`BaseTabs`, 쿼리 `scope`) → AC9 `ConceptNoteSection.vue` → AC14 `ConceptCheckQuiz.vue` → AC18 `UserPublicAnalyses.vue` → AC19 `ShowcaseView.vue`·`src/api/showcase.js`·라우트 `/showcase`

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- BE 테스트가 이 PC에서 느리다 (`common.config.*` 포함 18분, 다른 레인 Gradle과 겹침). 좁게 돌린다
- 공통 변경: `ConceptMapper.xml`(`publishedSearchWhere` `c.` 별칭), `ConceptSummaryResponse` 필드 3개, `UserWithdrawalService`(+테스트), `FlywayMigrationTest`, `SecurityConfig`, CODEOWNERS → PR에 @whans1996 멘션. PR 본문 `Roadmap: WP-13a`, `Refs #369`
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
