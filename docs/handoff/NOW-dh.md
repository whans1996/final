# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-11 12:20 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-14-demo-mode

## 현재 기능
**WP-14 시연 자동화 준비** (`feature/WP-14-demo-mode`, develop 합침). 12/11 보완 점검(4·5단계 + 1단계 G3)이 끝났고, #455(묻기 탭 테스트 날짜 고정값)는 PR #459로 12/11에 머지했다. G3 보고서 `docs/점검/2026-12-11-보완점검-G3.md`(미커밋)의 D12~D15는 결정 대기.

## 진행 상태
- [x] 보완 점검 4단계 스킬·5단계 유사 서비스·1단계 G3 (IMP-G3-01~20)
- [x] D16·D17 → 이슈 #455(머지 PR #459)·#456 마스킹·#457 삭제 정리·#458 흐름 한도
- [ ] G3 남은 결정 D12(흐름 한도 방식)·D13(선별 밖 파생 정보)·D14(mermaid 지움)·D15(첫 화면 관리 패널 접기)
- [ ] WP-14 spec 작성·승인 (`docs/specs/WP-14-*.md` 없음)

## 바로 다음 할 일
1. (12/12, 새 세션 Opus/high) `/spec WP-14`: `docs/로드맵.md` WP-14 행, `docs/specs/V-3-e2e-coverage-injection.md`, `scripts/demo.mjs`·`scripts/lib/demo/scenes.mjs`, 기획서 7.8절. 범위 = `--demo`(headed·PageDown·영상)·장면 2 URL 분석·사전 분석 전환·마무리 장면 + **WP-5 AC14 코드 지도 단계 배지 E2E**(G3 IMP-G3-19, 장면 3, mock 흐름 fixture에 fileId 필요)
2. #458 흐름 한도는 시연 배포(O-1b) 전에: `FlowService.request()`에 `llmBudget.available()` + `AiLimitKind.FLOW`(D12 결정 뒤)
3. 보완 점검 다음 묶음 G5 (IMP-B02~B06 "인출 먼저 S 묶음" 함께 확인, B04는 B의 #416 머지 뒤)

## 막힌 점
- 없음

## 주의
- `docs/점검/` 12-07·12-11 문서 6개(G3 포함) 커밋 안 함
- G3 화면 산출물 `.harness/research/g3/`(git 무시). 커버리지 패키지별 수치 못 냄(G12 후보)
- `.harness/auth.json` 만료 · `GMS_CLIENT` 기본 spring-ai, bootJar 136MB → 배포 VM 업데이트 때 확인
- CodeQL·Dependabot 꺼짐 → G11에서 결정 (D5)
