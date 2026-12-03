# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-03 15:22 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/I-2-project-pitch

## 현재 기능

**I-2 소개 스크립트·기술 선택 이유·Markdown 내보내기 (프로젝트 기준)** · 브랜치 `feature/I-2-project-pitch` · spec `docs/specs/I-2-project-pitch.md` **APPROVED** (12-03) · 로드맵 I-2 12/02~12/08 · `/implement` 마무리 단계

## 진행
- ✅ AC1~AC17 모두 green: BE `POST·GET /api/analyses/{id}/pitch`, `GET /portfolio`(text/markdown, `PortfolioMarkdown`), V28 `analysis_pitches` / FE SC-31 탭 `?tab=pitch`·내보내기·갱신 안내
- ✅ develop 합침(9d59ff4): B의 V27(#329)과 겹쳐 내 마이그레이션은 V28로 `git mv`, ERD·spec 번호 고침
- ✅ 산출물 06 SC-31·03 ERD·01 I-2·09 DS-06, conventions 3절 `PITCH`, CODEOWNERS `pitches.*`·`pitchFormat.*`

## 바로 다음 할 일
1. push 확인 (pre-push 전체 검증. 직전 실패는 CODEOWNERS 누락 + 느린 PC 시간 테스트 #278)
2. contract-checker (spec 3절 ↔ openapi.json ↔ `src/api/pitches.js`)
3. ui-verifier: BE `bootRun --spring.profiles.active=local` + FE `npm run dev` → SC-31 `/projects/{id}/interview?tab=pitch` NONE→만들기→DONE(mock), 내보내기, 1280·375, 라이트·다크
4. `node scripts/export-schema.mjs`(Docker)로 `Schema.sql` 다시 생성 → `/pr-review`

## 막힌 점 / 결정 필요
- 없음

## 주의
- `.github/CODEOWNERS`(공통) 변경 → PR 본문 "공통 코드 변경"에 적고 @JoonseobKim 멘션
