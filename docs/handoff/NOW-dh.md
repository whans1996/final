# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 22:48 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/W-1-web-outer-layer

## 현재 기능

**W-1 실행 흐름에 웹 바깥 층** (12/07~, 계획 12/08~12/14) · 브랜치 `feature/W-1-web-outer-layer` · spec `docs/specs/W-1-web-outer-layer.md` **APPROVED** (12-07) · 사용자 지시(12-07): 구현 → `/pr-review` → PR, 머지 직전까지 진행

## 진행
- ✅ BE AC1~AC10 (f920e52a·7adf5391), FE AC11·AC12 (b911b495), contract-checker 지적(`empty` 누출) 반영 (33db5cb9)
- ✅ ui-verifier AC13: 데스크톱·375px 문제 0건, 다크 계산 색 확인 (브랜치 BE 8091·DB `vibenote_w1`·FE 5175 임시 설정으로 띄워 점검, 둘 다 끔)
- ✅ 산출물 01 W-1 행·06 SC-07 웹 바깥 층·07 생성, spec 체크리스트 (ae96998d, push됨)
- ✅ reviewer 반영 (1afdac72): 캐시 조건 `edgesTruncated` → 숨은 `budgetExhausted`, 동시 조회 1회·삭제 시 비움, 375px 긴 근거 `min-w-0 wrap-anywhere`(긴 이름 실측 OK), `aria-controls`, 테스트·spec 문구
- 🟡 **PR #427** 열림 (12-07 22:5x) · CI 진행 · Codex 요청·대기 중 (`codex-review.mjs 427 --request --wait --status`)

## 바로 다음 할 일
1. Codex 루프: `node scripts/codex-review.mjs 427 --request --wait --status` → FINDINGS면 실패 테스트부터 고치고 push 반복, COMPLETE까지
2. CI 초록 + COMPLETE 뒤 완료 표시 커밋 `docs(W-1): 완료 표시 (spec DONE)`: spec 헤더 `DONE (PR #427)`·체크리스트 나머지, 로드맵 33행 W-1 시작 12/07·끝 그날, WBS(04) 128행 `12/07~끝 | | PR #427 | ✅`, 간트(05) 117행 `:done, rw1, 2026-12-07, nd`
3. 그 뒤 사람이 GitHub에서 머지 (PR 본문에 @JoonseobKim 멘션: application.yml 1줄·openapi)
- 작업 트리의 `docs/점검/2026-12-07-학습설계-최종정리.md`는 이 세션 것이 아님 → 커밋하지 않는다

## 막힌 점 / 결정 필요
- 없음 · 7일 넘은 이슈 제안: #121 → WP-5 흡수, #251 → ST-1, #266 → wontfix (사람 확인)

## 주의
- 구조 응답 JSON·openapi 구조 스키마는 바뀌면 안 된다 (httpCalls는 `@JsonIgnore`·`@Schema(hidden)`)
- 메인 BE 8080은 다른 DB(`vibenote_wp9`)의 옛 코드다. 화면 점검은 브랜치 BE를 따로 띄운다
