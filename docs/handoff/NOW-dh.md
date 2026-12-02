# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 22:01 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-2b-ncs-learning

## 현재 기능

**K-2b NCS 능력단위 기준 학습** · 브랜치 `feature/K-2b-ncs-learning` (push함) · spec `docs/specs/K-2b-ncs-learning.md` **APPROVED** (12-02) · 로드맵 K-2b 12/03~12/05 · Opus/high

## 진행
- ✅ K-2a PR #328 머지 (12/02 21:19 KST, 로드맵 날짜와 같아 재조정 없음)
- ✅ K-2b spec 초안: AC1~AC13. 사용자 선택 3개(대시보드 절·학습함÷연결 카드, T-1a 능력단위 막대 추가, 서버가 최대 5장 담기)
  - API: 새 `GET /api/users/me/ncs-progress`, 새 `POST /api/review-plans/ncs-units/{code}`, T-1a 상세에 `ncsUnits` 추가
  - DB: `V26__review_plan_reason_ncs.sql` (reason ENUM에 NCS)

## 바로 다음 할 일
1. `/implement K-2b` (사용자: 머지 전까지 진행). V26 마이그레이션 → AC1·2 `NcsProgressApiTest` red부터
2. 이어서 `/pr-review` → PR (머지는 사용자)

## 막힌 점 / 결정 필요
- 없음 (spec 10절)

## 주의
- K-2a worktree(`.claude/worktrees/k2a`)는 정리됨. BE·FE는 develop 기준으로 다시 띄운다
- 복습 담기 화면은 B 파일 `components/concept/NcsUnitPicker.vue`를 고치지 않고 재사용. 고치게 되면 PR에서 @JoonseobKim
- bash heredoc·node -e 안의 정규식 역슬래시는 깨진다 → Edit 도구로 쓴다
