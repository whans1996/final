# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-05 19:25 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-2-deploy-base

## 현재 기능

**WP-2 배포 기반** (운영 항목 뺌, 기획서 7.8절 35) · 브랜치 `feature/WP-2-deploy-base` · 이슈 #358·#293 · spec `docs/specs/WP-2-deploy-base.md` **APPROVED 12-05** · `/pr-review` 6단계(push·PR 생성) 중

## 진행
- ✅ 구현·로컬 compose 연습·ui-verifier·contract-checker (`780ced50`~`f923de05`)
- ✅ /pr-review 점검 반영: `d5877db` LevelSwitcher resetsAt(계약) · `49b9307` 인증 요청 한도 인코딩 경로 우회(반드시 수정) · `b62deab` 배포 파일(prod 고정·키만 전달·백업/복구·latest·README) · `5058c24` blob 해시 순 · `a6f8b84` AC25 감시 테스트
- ✅ 리뷰 반영 뒤 compose 다시 확인: ACTIVE=demo → prod,demo, root 비밀번호 없음, %6Cogin 11번째 429, 백업→추가 테이블→복구 OK, `down -v` 완료
- 후속: #382(B), #383(A, 결정 필요: 비상 스위치 중 다시 시도 소진)

## 바로 다음 할 일
1. `git push` → `gh pr create --base develop --title "feat(WP-2): 배포 기반 — compose·Caddy·prod 가드·데모 계정·LLM 비용 가드·멈춘 작업 감시·원문 공유 저장" --body-file .harness/pr-WP-2.md`
2. `gh pr checks <PR>` → `node scripts/codex-review.mjs <PR> --request --wait --status` (run_in_background) → FINDINGS면 판단·수정 루프
3. COMPLETE·CI 초록 → 완료 표시 커밋(spec DONE·로드맵 WP-2 끝 12/05·WBS·간트) + B 넘겨주기 `handoff` 이슈(12/06 A→A·B, @JoonseobKim, deploy/README.md 링크) → 사람이 머지

## 막힌 점 / 결정 필요
- #383 처리 방식(사용자 결정). PR 머지를 막지는 않는다

## 주의
- Python으로 파일을 쓸 때 `newline=''` 필수 (CRLF면 spotless 실패)
- 공통 파일 변경 → PR에서 @JoonseobKim 멘션 (초안 "공통 코드 변경" 절)
- 📥 EV-2 v2 점수(B→A) 프롬프트 개선 검토: EV-3(12/15~16)에서. GMS 키 12/09 만료
