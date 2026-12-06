# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 11:11 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-13a-cards-showcase

## 현재 기능

**WP-13a 카드 학습·공개 분석** · spec `docs/specs/WP-13a-cards-showcase.md` **APPROVED (김준섭 12-06)** · 브랜치 `feature/WP-13a-cards-showcase` · 구현 전
(WP-13을 13a(12/07~12/08)·13b(12/09~12/11)로 나눔, 기획서 7.8절 38. EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ spec AC1~AC20 승인 (G4 필수, G6·I8·U8·P14 나중). 결정: A2는 글·댓글 삭제·신고 대기열만 13b 나중, 회원 정지·J5 뺌 / G6 = 카드 요약 자동 4지선다 / I8 = 메모 + 내 카드 탭
- ✅ 나누기 반영: 로드맵 WP-13a·13b 행, WBS·간트, 기획서 7.8절 38·4절, 결정로그, 이슈 #369 본문·제목, #394에 "WP-13b 흡수" 댓글

## 바로 다음 할 일
1. `/clear` → `/implement WP-13a` (Opus/high). 순서: `node scripts/next-migration.mjs`로 번호 확인 → `V40__concept_notes.sql` → BE red 테스트 `ConceptLearningStatusTest`(AC1~AC3·AC8: `ConceptMapper.xml` 목록·상세 쿼리에 `LearningMapper.conceptStates` include LEFT JOIN + review_plans TODO + concept_wishes + concept_notes) → `ConceptNoteControllerTest`(AC5~AC7) → `ConceptCheckControllerTest`·`ConceptCheckMaskerTest`(AC11~AC13, 고정 Clock) → `ShowcaseControllerTest`(AC15~AC17, 새 패키지 `showcase/`) → FE
2. 12/09 전에 새 세션에서 `/spec WP-13b` (J1·J3+#394·J4·J7·A2 일부)

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- G4는 A의 `LearningMapper.xml` `conceptStates`를 include로 읽기만 한다 (고치지 않음). WP-7(12/07~12/08)이 학습 규칙을 바꾸면 그대로 따른다
- `SecurityConfig`·`ConceptMapper.xml`·`UserProfileView.vue`·`UserWithdrawalService`는 공통 → PR에 @whans1996 멘션. PR 본문 `Roadmap: WP-13a`, `Refs #369` (닫기는 13b)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
