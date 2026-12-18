# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-18 20:42 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/issue-546-deploy-audit

## 현재 기능

**AU-1 배포 점검(12-18) 반영** (이슈 #546, 하나의 PR) · 브랜치 `feature/issue-546-deploy-audit` · spec `docs/specs/AU-1-deploy-audit-1218.md` (DRAFT) · 로드맵 AU-1 (12/18~12/20, 행 추가 예정) · Opus/high
함께 진행 중: **O-1b 최종 배포** · 브랜치 `feature/O-1b-final-deploy` (PR② 기록 대기, 사람 작업)

## 진행

- [x] 이슈 #546·점검 메모 읽기, 코드 확인(QuizResponseParser·QuizEvidence·QuizRegenerationRunner·StructureAnalyzer·StructureScope)
- [x] 면접 공개 자료 8개 조사 → spec 2.6절
- [x] spec 초안 AC1~AC68 (C1 B 버그 → C2 지도 → C3 파일 → C4 퀴즈·복습 → C5 면접 → C6 디자인 → C7 문구 → C8 운영)
- [ ] 사용자 승인 + 9절 결정 4개 (아카이브 상한·기본 브랜치·청중 digest·문의)
- [ ] /implement C1부터 (AC별 실패 테스트 먼저)

## 바로 다음 할 일

1. 승인 받으면 spec 상태 APPROVED, 로드맵 `AU-1` 행(트랙 6 사용자점검, 12/18~12/20, Opus/high)·결정로그 한 줄 추가, `docs(AU-1): spec 승인` 커밋·push
2. C1 AC1: `QuizResponseParserTest#AC1_규칙을_어긴_문항만_버리고_남은_문항은_살린다` red → `QuizResponseParser.parse`가 `DropStats` 반환하게
3. AC7 재현: `StructureAnalyzerLargeRepoTest`로 이 저장소 크기 합성 입력(Java 400·JS/Vue 300) → 예산 소진 여부 확정. `StructureScope.limit` 나머지 순위를 층·최상위 패키지 round-robin으로(AC8)

## 막힌 점 · 주의

- 승인 전 구현 금지. 실제 LLM·VM·`.env`·GitLab push는 사람
- B 영역 파일(개념·커뮤니티·디자인 공통) 수정 → PR에서 @JoonseobKim 멘션
