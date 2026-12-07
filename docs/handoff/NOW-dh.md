# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 16:08 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-9-interview-cover-letter

## 현재 기능

**WP-9 면접·자소서** (12/08~12/09) · 브랜치 `feature/WP-9-interview-cover-letter` · spec `docs/specs/WP-9-interview-cover-letter.md` **APPROVED** · #365·#404 흡수

## 진행
- ✅ BE 필수 커밋: V53(`cover_letter_checks`, `llm_usage_logs.stage` VARCHAR(40))·V54 (WP-4 PR② V52와 겹쳐 이동), `coverletter` 패키지(AC1~AC18), AC30 MATERIAL(빈칸 3개 미만 형식 오류, 12-07 결정), AC19 `{{ownershipSection}}`, AC20 피드백 P5, AC21 `teamProject`, AC43 never()를 id로·`Mockito.reset`. openapi.json 갱신
- ✅ 전체 BE 1회(2738개) 실패 6개는 spec 변경 탓(사용량 5종·ErrorCode 접두사·템플릿 검사) → 고침, 관련 클래스 재실행 통과
- 남은 BE: AC28(L5 복습), AC29(L6 jobMatch, 지금 늘 null), AC31~AC36(I6·I7·K4·P10·T3)

## 바로 다음 할 일
1. (새 세션 권장) FE 필수 AC22~AC27: `frontend/src/api/coverLetters.js`(requestCoverLetter·fetchCoverLetters·fetchCoverLetter·deleteCoverLetter·deleteCoverLetterOriginal, TEXT_MIN 50·TEXT_MAX 3000), `utils/coverLetterLabels.js`, `components/coverletter/CoverLetterTab.vue`·`CoverLetterInput`·`CoverLetterResult`·`CoverLetterSentence`·`CoverLetterEvidencePanel`·`CoverLetterQuestions`·`CoverLetterStrengths`·`CoverLetterHistory`, `ProjectInterviewView.vue` 세 번째 탭 `?tab=cover-letter`, `InterviewTab.vue` T4(`teamProject` false면 담당 안내 없음), `AiRemainingNote` `COVER_LETTER` 문구. 실패 테스트 먼저 `CoverLetterTab.spec.js`·`CoverLetterResult.spec.js`에 `WP-9 AC22 *`
2. 그다음 BE 나중 AC28·AC29 (`CoverLetterService.addReview`·`jobMatch` with `AnalysisJobFocusService.getFocus`)
3. 산출물 03 ERD·Schema.sql(`node scripts/export-schema.mjs`), 01·06·07·08, `/terms` 수집 항목

## 막힌 점 / 결정 필요
- 7일 넘은 이슈 제안: #121 → WP-5 흡수, #251 → ST-1, #266 → wontfix (사람 확인)

## 주의
- 자소서 fixture·예시는 팀이 쓴 글만 (eval 금지, R14). 응답 evidence에 `fileId`도 들어감(spec은 path·줄만, FE 링크용 — contract-checker 때 확인)
- 공통 `ErrorCode`·`AiLimitKind`·`MockLlmClient`·`AnalysisRecovery`·`TeamOwnershipReader` 고침 → PR에서 @JoonseobKim
- 새 FE 파일은 `tailwindMigration.spec.js` 배열·개수에. 레인 wp-4 폴더로 cd 금지
