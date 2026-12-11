# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-11 13:08 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-14-demo-mode

## 현재 기능
**WP-14 시연 자동화 준비** (`feature/WP-14-demo-mode`, develop 합침). 12/11 보완 점검(4·5단계 + 1단계 G3)에 이어, 사용자 요청으로 **분석·학습 전수 점검**(서브에이전트 6개 + 메인 재확인)을 마쳤다 → `docs/점검/2026-12-11-분석학습-전수점검.md`(미커밋). G3 D12~D15, 전수 점검 D18~D24는 결정 대기.

## 진행 상태
- [x] 분석·학습 전수 점검 (뿌리 문제 5개, 영역별 A/M/C/Q/I/J 항목, 0~6단계 설계, D18~D24)
- [x] D24 → 0단계 이슈 #460~#466 등록 (#463만 area:B)
- [ ] 전수 점검 D18~D23 결정
- [ ] G3 남은 결정 D12~D15
- [ ] WP-14 spec 작성·승인 (`docs/specs/WP-14-*.md` 없음)

## 바로 다음 할 일
1. 0단계 이슈 처리 (`feature/issue-<n>-slug`): #460 면접 채점·이력, #461 카드 공통 본문(`utils/conceptLevels.js:39`, 공통→상대 멘션), #462 실패 흐름 바깥 층, #464 학습 집계, #465 수준 빠진 단위, #466 여정. 남은 결정 D18~D23은 보고서 6절
2. (새 세션 Opus/high) `/spec WP-14`: `docs/로드맵.md` WP-14 행, `docs/specs/V-3-e2e-coverage-injection.md`, `scripts/demo.mjs`·`scripts/lib/demo/scenes.mjs`. 범위 = `--demo`·장면 2 URL 분석·사전 분석 전환·마무리 + WP-5 AC14 단계 배지 E2E
3. #458 흐름 한도는 시연 배포(O-1b) 전에 (D12 결정 뒤)

## 막힌 점
- 없음

## 주의
- `docs/점검/` 12-07·12-11 문서 7개(G3·전수 점검 포함) 커밋 안 함
- 전수 점검의 실제 LLM 품질(식별자 환각, 흐름이 인터페이스에서 멈추는지)은 미확인 → 사람 요청 시 prompt-evaluator
- `.harness/auth.json` 만료 · `GMS_CLIENT` 기본 spring-ai, bootJar 136MB → 배포 VM 업데이트 때 확인
- CodeQL·Dependabot 꺼짐 → G11에서 결정 (D5)
