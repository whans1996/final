# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 11:19 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/LP-1-landing

## 현재 기능

**LP-1 랜딩 SC-01** · 브랜치 `feature/LP-1-landing` · spec 아직 없음 (`/spec LP-1` 다음) · 로드맵 LP-1 12/01~12/06 (Opus/high)

## 진행

- ✅ U-1c PR #277 머지 (11/30), SD-1 PR #279 머지 (11/30, A)
- ✅ 첫 커밋 `docs(LP-1): LP-1·SF-1 일정 당김`: 로드맵 LP-1 12/01~12/06·SF-1 12/04~12/05, 04 WBS·05 간트, 기획서 7.5(시드 플래그 확인 날짜), 결정로그 새 행
- ⬜ `/spec LP-1`

## 바로 다음 할 일

1. `/spec LP-1` → `docs/specs/LP-1-landing.md`. 입력: 기획서 SC-01·화면 설계서 SC-01, `docs/specs/SD-1-landing-sample.md` 3절(B가 쓸 계약)
2. AC에 넣을 것: `source.attribution`·`source.url` 표시, 1~`headerLines`줄 접기(`CodeViewer`에 처리 추가), MYBATIS edge `line`(고정 1)은 형광펜 금지, 카드 링크 `/concepts?keyword=<name>`, readingOrder는 `files`에 있는 3개(id 3·7·12)만 누르게
3. 데이터: `frontend/src/views/landing/sample.json`(A 소유, import만). `lineHint` "L25-L30" → `{start,end}` 변환 필요
4. U-1d(GSAP 연출, 12/12~)는 LP-1 뒤라 LP-1 범위에 넣지 않는다

## 막힌 점 / 결정 필요
- 없음
## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 미머지 원격 브랜치 `feature/issue-241-fe-deps-check`(harness, NOW 문서 커밋 1개) 남아 있음
