# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 13:47 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-13a-cards-showcase

## 현재 기능

**WP-13a 카드 학습·공개 분석** · spec `docs/specs/WP-13a-cards-showcase.md` **APPROVED** · 브랜치 `feature/WP-13a-cards-showcase` · BE 구현 중
(EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ BE AC1~AC3·AC8 학습 상태(`LearningStatus`, `ConceptMapper.xml` `learningJoins`·`learningStatusExpr`·`mineJoins`, `ConceptListRow`)·`status`·`scope` 필터 (`ConceptLearningStatusTest`)
- ✅ BE AC5~AC7 메모 `V40__concept_notes.sql`, `concept/note/` (`ConceptNoteControllerTest`), 탈퇴 시 삭제 (`UserWithdrawalService`)
- ⬜ G6 확인 문항 (AC11~AC13) — 초안이 scratchpad에 있었으나 세션 밖에서는 없음. `concept/check/` `ConceptCheckService`(씨앗 = id*1000003 + epochDay, `findAllPublishedSummaries`로 같은 분류 3장, 모자라면 다른 분류), `ConceptCheckMasker`
- ⬜ 공개 분석 목록 AC15~AC17 (`showcase/`), SecurityConfig 공개 경로 2개, CODEOWNERS
- ⬜ FE 전부 (AC4·AC9·AC10·AC14·AC18·AC19), 산출물 06·01·03

## 바로 다음 할 일
1. `concept/check/` 구현 + `ConceptCheckControllerTest`(`@TestBean Clock` MutableClock, 테스트 전용 분류 `zck*cat`)·`ConceptCheckMaskerTest` → `SecurityConfig.PUBLIC_GET_PATHS` CONCEPT 블록에 `/api/concepts/{id:\\d+}/check`
2. `showcase/` `ShowcaseControllerTest` AC15~AC17 (조건 = WP-1 `viewable` 공개 갈래), PUBLIC_GET에 `/api/public-analyses`
3. FE: `LearningStatusBadge.vue` → `ConceptStatusChips.vue` → 목록 탭 → `ConceptNoteSection.vue` → `ConceptCheckQuiz.vue` → `UserPublicAnalyses.vue`·`ShowcaseView.vue`

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- `ConceptMapper.xml` `publishedSearchWhere`를 `c.` 별칭으로 바꿈(K-2a ncsUnit 줄 포함), `ConceptSummaryResponse`에 필드 3개(7인자 생성자 유지), `UserWithdrawalService`·`UserWithdrawalServiceTest`·`SecurityConfig`·`UserProfileView.vue`는 공통 → PR에 @whans1996 멘션. PR 본문 `Roadmap: WP-13a`, `Refs #369`
- G4는 A의 `LearningMapper.conceptStates`를 include로 읽기만 한다
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
