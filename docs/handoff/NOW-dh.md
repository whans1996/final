# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-03 14:38 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/I-2-project-pitch

## 현재 기능

**I-2 소개 스크립트·기술 선택 이유·Markdown 내보내기 (프로젝트 기준)** · 브랜치 `feature/I-2-project-pitch` · spec `docs/specs/I-2-project-pitch.md` **APPROVED** (12-03) · 로드맵 I-2 12/02~12/08 · `/implement` 진행 중

## 진행
- ✅ AC2·AC3 `PitchPrompts`·`PitchResponseParser` (0ac1a14)
- ✅ AC1·AC4~AC11 BE: V27 `analysis_pitches`, `PitchController` `POST·GET /api/analyses/{id}/pitch`, `PitchService`·`PitchGenerator`·`PitchSaveService`·`PitchLauncher`, `AnalysisRecovery`, `ErrorCode` `PITCH_409·429·001`, `AnalysisMapper.findFiles`에 `why_this_way` 추가, openapi.json — `PitchServiceTest`·`PitchGeneratorTest`·`PitchControllerTest` + interview·analysis 전체 green
- ✅ conventions 3절 `PITCH`, spec 테스트 계획·AC2 문구 정리

## 바로 다음 할 일
1. AC12·AC13: `interview/PortfolioMarkdown`(순수 함수, 입력 record: 프로젝트 이름·요약·기술 스택·레이어·버전 번호·커밋 sha·committedAt·sourceType·sourceUrl·level·generatedAt·PitchContent·면접 질문 목록) + `PitchService.portfolio(userId, analysisId)`(`checkOwned` → `checkViewableDetail`로 버전·커밋, `InterviewMapper.findByAnalysis/findQuestions`) + `GET /api/analyses/{id}/portfolio` text/markdown·`Content-Disposition filename*=UTF-8''…`. 테스트 `PortfolioMarkdownTest`(단위)·`PitchControllerTest`(헤더·409 PITCH_001·404)
2. FE AC14~AC17: `src/api/pitches.js`, `components/interview/PitchTab.vue`·`PitchScriptCard.vue`·`TechChoiceList.vue`·`PortfolioExportButton.vue`·`InterviewUpdateNotice.vue`, `ProjectInterviewView.vue` 탭 `?tab=pitch`

## 막힌 점 / 결정 필요
- 없음

## 주의
- 김준섭 PR #335(P1)·#336(P2) 수정 뒤 재확인
