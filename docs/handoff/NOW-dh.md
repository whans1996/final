# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 09:19 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-26b-ts-react-structure

## 현재 기능

**F-26b ① TS·React 구조** · spec `docs/specs/F-26b-ts-react-structure.md` **APPROVED** (12-01) · 브랜치 `feature/F-26b-ts-react-structure` · 로드맵 12/02~12/08

## 진행
- ✅ PR #297(SF-1 넘겨주기 정리) 머지 확인 → develop 최신화 후 이 브랜치 생성
- ✅ spec 초안 AC1~AC14: TS·TSX·JSX·Vue lang=ts 토크나이저 + 타입 지우기(5.2) + 모듈 해석(.ts/.tsx/index) + 선별(GRAPH_EXCLUDED 제거, tsx·jsx 가중치 6, React 진입점) + #283 요청 경로 가중치 8 + 개요 API 인덱스 전체 탐지(`ApiEndpoint.fileSelected`, 흐름 입력 `findApiAndFlowFiles`) + #156 readingOrder `*` + #121 일부
- ✅ 범위 결정 반영(미커밋): F-21b → T2-3, S-1 이하 T2 번호 +1, F-26b2 = TS·React 전용 HTTP 패턴 (로드맵·기획서 6·7.4b·WBS·간트·진행현황·결정로그 12-01)

## 바로 다음 할 일
1. `/clear` 후 `/implement F-26b` (Opus/high) — 아래 3의 순서
2. ✅ #108·#121에 범위 변경 댓글 남김 (#121 본문은 구현 PR에서 남은 6개로 고침)
3. `/clear` 후 `/implement F-26b` (Opus/high): 순서 5.1 토크나이저(`JsTokenizer` 모드·JSX) → 5.2 `TsTypeEraser`(AC5 TS↔JS 대조 표) → 5.3 `JsModuleReader` SUFFIXES → 5.4 `ImportanceRanker` → 5.5 `findApiAndFlowFiles`·`ApiDetector` 순서·`HttpLinker` NOT_SELECTED → 5.6 프롬프트 3종 → FE `AnalysisOverviewTab.vue` AC13
4. 12/03 B→A SF-1 받기 (SF-1 spec 부록 C → K-3d spec), 병행 E-2·T-1·I-1b·I-2·K-2

## 막힌 점 / 결정 필요
- 없음

## 주의
- develop에 V20 있음 → F-26b는 마이그레이션 없음
- AC4로 기존 F-21a "Vue lang=ts PARSE_ERROR" 테스트 기대가 바뀐다 (의도된 변경)
- fixture는 합성 코드만. DS-02-09·10(eval TS 저장소) 금지, DS-09 데모는 AC7 수동 확인만
