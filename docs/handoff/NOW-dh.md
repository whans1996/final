# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-03 15:09 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/I-2-project-pitch

## 현재 기능

**I-2 소개 스크립트·기술 선택 이유·Markdown 내보내기 (프로젝트 기준)** · 브랜치 `feature/I-2-project-pitch` · spec `docs/specs/I-2-project-pitch.md` **APPROVED** (12-03) · 로드맵 I-2 12/02~12/08 · `/implement` 진행 중

## 진행
- ✅ AC2·AC3 (0ac1a14), AC1·AC4~AC11 BE API·V28 (ccc3fa4)
- ✅ FE AC14~AC17: `api/pitches.js`(`fetchPitch`·`requestPitch`·`downloadPortfolio` blob·에러 본문 JSON 읽기·`filenameFromDisposition`), `PitchTab`·`PitchScriptCard`·`TechChoiceList`·`PortfolioExportButton`·`InterviewUpdateNotice`·`EvidenceLinks`(질문 카드와 공통), `InterviewTab` `@status`, `ProjectInterviewView` 탭 `?tab=pitch`·내보내기·안내 — FE 전체 verify 통과
- 🟡 AC16 내보내기는 BE `GET /portfolio`가 아직 없음

## 바로 다음 할 일
1. AC12·AC13 BE: `interview/PortfolioMarkdown`(순수 함수) + `PitchService.portfolio` + `PitchController` `GET /api/analyses/{id}/portfolio` (`produces text/markdown;charset=UTF-8`, `Content-Disposition: attachment; filename*=UTF-8''{이름}-v{n}.md`), 테스트 `PortfolioMarkdownTest`·`PitchControllerTest#AC12·AC13`
2. contract-checker → ui-verifier(SC-31 1280·375, 라이트·다크) → 산출물(06 SC-31, 03 ERD·Schema.sql, 01 I-2, 09 DS-06) → `/pr-review`

## 막힌 점 / 결정 필요
- 없음

## 주의
- `.github/CODEOWNERS`(공통)에 `pitches.*`·`pitchFormat.*` 줄 추가 → PR 본문 "공통 코드 변경"에 적고 @JoonseobKim 멘션
- develop 합침(12-03): B의 `V27__review_plan_one_todo.sql`과 겹쳐 내 마이그레이션은 `V28__analysis_pitches.sql`
