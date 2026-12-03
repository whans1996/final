# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-03 16:00 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/I-2-project-pitch

## 현재 기능

**I-2 소개 스크립트·기술 선택 이유·Markdown 내보내기 (프로젝트 기준)** · 브랜치 `feature/I-2-project-pitch` · spec `docs/specs/I-2-project-pitch.md` **APPROVED** (12-03) · 로드맵 I-2 12/02~12/08 · `/implement` 끝 → `/pr-review` 차례

## 진행
- ✅ AC1~AC17 green, contract-checker 불일치 0, `Schema.sql` 재생성
- ✅ ui-verifier SC-31 통과 (기술 선택 카드 들여쓰기 `list-none ps-0`로 고침, 재확인 1280·375 정렬 일치). 스크린샷 `docs/산출물/screens/SC-31-project-pitch.png`
- AC17 안내 띠는 로컬 데이터가 없어 화면 확인 못 함(Vitest `ProjectInterviewView.spec.js` AC17 2개로 확인)

## 바로 다음 할 일
1. `/pr-review I-2` (새 세션 권장): verifier(all)·reviewer·contract-checker → PR 본문 `Roadmap: I-2`, `node scripts/pr-screens.mjs SC-31`, "공통 코드 변경" `.github/CODEOWNERS` + @JoonseobKim, O-1 메모(다른 출처 배포면 `Access-Control-Expose-Headers: Content-Disposition`) → 완료 표시(spec DONE, 로드맵·WBS·간트 I-2 끝 날짜)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 로컬 BE(8080)·FE(5173)는 이 브랜치로 실행 중, 로컬 DB에 V27·V28 적용됨 → develop(V28 없음)으로 BE를 띄우면 Flyway 검증 실패 가능
- 점검용 계정 2개·ZIP 분석(project 34·35)이 로컬 DB에 생김 (mock, 비용 없음)
- `.github/CODEOWNERS`(공통) 변경 → PR에서 @JoonseobKim 멘션
