# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-11 11:22 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-14-demo-mode

## 현재 기능
**보완 점검 (일정 무관, 브랜치 `feature/WP-14-demo-mode` 위에서 문서만)**: 12/11 4단계(스킬)·5단계(유사 서비스)에 이어 **1단계 G3(분석 결과 설명) 보고서 완료** `docs/점검/2026-12-11-보완점검-G3.md` (IMP-G3-01~20, D11~D17, 미커밋). 사람 결정 대기. WP-14 시연 자동화는 12/12.

## 진행 상태
- [x] WP-15 Spring AI·RAG 챗봇 머지 (PR #452, 12/10, follow-up #453)
- [x] 보완 점검 4단계 스킬·5단계 유사 서비스 (D1~D10 확정, IMP-B01 → #454)
- [x] G3 점검: AC 약 190개 정본 기준 미충족 없음, IDOR 없음. BE 795 통과, FE 1052 통과·1 실패(아래 ⚠️)
- [ ] G3 결정 D11~D17 → 이슈 등록(추천: 01 마스킹·02 삭제 정리·03 흐름 한도만 지금)
- [ ] WP-14 spec 작성·승인 (`docs/specs/WP-14-*.md` 없음)

## 바로 다음 할 일
1. ⚠️ (D17) `frontend/src/components/analysis/__tests__/CodeQaPanel.spec.js:15` `resetsAt: '2026-12-11T00:00:00+09:00'` → `2099-01-01T00:00:00+09:00`(SelfExplainPanel.spec.js:19처럼). 12-11 0시부터 AC30 테스트가 늘 실패해 FE PR CI·pre-push를 막는다. 이슈 브랜치 `feature/issue-<n>-qa-test-date`, `test(WP-11): …`
2. 사람이 G3 보고서 8절 D11~D17 결정 → D16대로 IMP-G3-01·02·03 follow-up 이슈(area:A) 등록
3. (12/12) `/spec WP-14`: `docs/로드맵.md` WP-14 행, `docs/specs/V-3-e2e-coverage-injection.md`, `scripts/demo.mjs`·`scripts/lib/demo/scenes.mjs`, 기획서 7.8절. 범위 = `--demo`(headed·PageDown·영상)·장면 2 URL 분석·사전 분석 전환·마무리 장면 + **WP-5 AC14 코드 지도 단계 배지 E2E(G3 IMP-G3-19, mock 흐름 fixture에 fileId)**
4. 보완 점검 다음 묶음 G5 (IMP-B02~B06 "인출 먼저 S 묶음" 함께 확인, B04는 B의 #416 머지 뒤)

## 막힌 점
- 없음

## 주의
- G3 화면 점검 산출물 `.harness/research/g3/`(git 무시), 서버 껐음. 커버리지 패키지별 수치는 못 냄(G12 후보)
- `.harness/auth.json` 만료 → 화면 점검 전 다시 만들기 · `GMS_CLIENT` 기본 spring-ai, bootJar 136MB → 배포 VM 업데이트 때 확인
- `docs/점검/` 12-07·12-11 문서 5개는 커밋 안 함 · CodeQL·Dependabot 꺼짐 → G11에서 결정 (D5)
