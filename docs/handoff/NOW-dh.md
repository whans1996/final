# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-07 23:07 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/W-1-web-outer-layer

## 현재 기능

**W-1 실행 흐름에 웹 바깥 층** (12/07~, 계획 12/08~12/14) · 브랜치 `feature/W-1-web-outer-layer` · spec `docs/specs/W-1-web-outer-layer.md` **APPROVED** (12-07) · 사용자 지시(12-07): 구현 → `/pr-review` → PR, 머지 직전까지 진행

## 진행
- ✅ BE AC1~AC10 (f920e52a·7adf5391), FE AC11·AC12 (b911b495), contract-checker 지적(`empty` 누출) 반영 (33db5cb9)
- ✅ ui-verifier AC13: 데스크톱·375px 문제 0건, 다크 계산 색 확인 (브랜치 BE 8091·DB `vibenote_w1`·FE 5175 임시 설정으로 띄워 점검, 둘 다 끔)
- ✅ 산출물 01 W-1 행·06 SC-07 웹 바깥 층·07 생성, spec 체크리스트 (ae96998d, push됨)
- ✅ reviewer 반영 (1afdac72): 캐시 조건 `edgesTruncated` → 숨은 `budgetExhausted`, 동시 조회 1회·삭제 시 비움, 375px 긴 근거 `min-w-0 wrap-anywhere`(긴 이름 실측 OK), `aria-controls`, 테스트·spec 문구
- ✅ **PR #427** CI 초록 · Codex ✅ fe24f34 (재리뷰 2회, 지적 0, CODEOWNERS 줄은 CI codeowners 검사로 추가) · 완료 표시 커밋(spec DONE, 로드맵·WBS·간트 12/07)

## 바로 다음 할 일
1. **사람이 GitHub에서 PR #427 머지** (Squash 불필요, wip 없음). 그 전에 develop에 새 머지가 있으면 `git merge origin/develop` → push → CI 초록 확인
2. 머지 뒤 `/clear` → `/pickup`: 머지일이 12/07이 아니면 다음 브랜치 첫 커밋으로 로드맵 33행·WBS 128행·간트 117행 끝 날짜를 고친다 → 다음 V-3 (`node scripts/roadmap.mjs --next --after W-1`)
- 작업 트리의 `docs/점검/2026-12-07-학습설계-최종정리.md`는 이 세션 것이 아님 → 커밋하지 않는다

## 막힌 점 / 결정 필요
- 없음 · 7일 넘은 이슈 정리 끝 (12-07): #121 → WP-5 흡수, #251 → ST-1, #266 wontfix 닫음

## 주의
- 구조 응답 JSON·openapi 구조 스키마는 바뀌면 안 된다 (httpCalls는 `@JsonIgnore`·`@Schema(hidden)`)
- 메인 BE 8080은 다른 DB(`vibenote_wp9`)의 옛 코드다. 화면 점검은 브랜치 BE를 따로 띄운다
