# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-03 14:18 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/I-2-project-pitch

## 현재 기능

**I-2 소개 스크립트·기술 선택 이유·Markdown 내보내기 (프로젝트 기준)** · 브랜치 `feature/I-2-project-pitch` · spec `docs/specs/I-2-project-pitch.md` **APPROVED** (12-03) · 로드맵 I-2 12/02~12/08 · `/implement` 진행 중

## 진행
- ✅ AC2 `PitchPrompts`(면접 입력 재사용 + 파일 목록 `whyThisWay`), AC3·AC4 일부 `PitchResponseParser`(근거·개념 검증은 `InterviewResponseParser` 재사용, 패키지 공개로 엶) — `PitchPromptsTest`·`PitchResponseParserTest` green
- ✅ `LlmStage.PITCH`, `prompts/pitch/{beginner,junior,senior}.md`(`{{levelGuide}}`), `llm-schemas/pitch.json`, `llm-fixtures/pitch.json`(근거 fileNo 1·L1), `application.yml` `pitch.*`, `PitchProperties`
- 🟡 `V27__analysis_pitches.sql` 작성(미커밋, AC1과 함께)

## 바로 다음 할 일
1. AC1·AC4~AC11 BE: `AnalysisPitch`(domain)·`PitchMapper`(+ `mapper/interview/PitchMapper.xml`, content는 `JsonTypeHandler` javaType `PitchContent`)·`PitchSaveService`(findPending·complete·markFailed REQUIRES_NEW·failInterrupted·onAnalysisDeleted)·`PitchGenerator`(`InterviewGenerator` 그대로, `templates.render(LlmStage.PITCH, level, {projectName, overview, fileList, concepts, code})`)·`PitchRequestedEvent`·`PitchLauncher`·`PitchService`(`InterviewService.request` 패턴, `PITCH_409·429`)·`PitchResponse`·`PitchController` `/api/analyses/{id}/pitch`, `AnalysisRecovery`에 `pitchSaveService.failInterrupted()`, `ErrorCode` `PITCH_409·429·001`
2. 테스트: `PitchControllerTest`·`PitchGeneratorTest`·`PitchSaveServiceTest` (`InterviewTestSupport` 상속, `@MockitoBean PitchGenerator`)
3. AC12·AC13 `PortfolioMarkdown` + `GET /portfolio`, 그 뒤 FE AC14~AC17

## 막힌 점 / 결정 필요
- 없음

## 주의
- spec AC2 "InterviewPrompts에서 공통 함수로 빼서"는 `InterviewPrompts.input()`을 그대로 불러 재사용하는 것으로 했다(동작 불변). spec 문구를 구현 때 맞춘다
- 김준섭 PR #335(P1)·#336(P2) 수정 뒤 재확인
