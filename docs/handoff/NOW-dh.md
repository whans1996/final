# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-04 16:40 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/AM-1-tailwind-a-screens

## 현재 기능

**AM-1 A 화면 Tailwind 이전·다크 확인 + #243 FOLLOW_SYSTEM** · 브랜치 `feature/AM-1-tailwind-a-screens` · spec `docs/specs/AM-1-tailwind-a-screens.md` APPROVED (12-04) · PR 전
- AM-1 일정 12/09~12/11 → 12/04~12/05로 당김 (로드맵·WBS·간트·결정로그 9a1c217)

## 진행
- ✅ AC10·AC11 1ca6646 (FOLLOW_SYSTEM=true, index.html matchMedia, 토글 3단계). 브라우저 OS 다크 에뮬레이션으로 확인함
- ✅ AC1~AC3 0bd2827: 35개 파일 이전, 배열 124개, FE 전체 1,823개 통과. 480·720·768px는 `min-[..]:`로 유지(CD-1b 예외)
- 🟡 ui-verifier 점검 중 (AC4~AC7): 로컬 BE(local, `ADMIN_BOOTSTRAP_EMAIL`=테스트 회원 B) + FE dev, 테스트 회원 A `.harness/auth-am1.json`(분석 43·팀 8·챌린지 1·userId 49), 다크는 `node .harness/make-dark-auth.mjs`

## 바로 다음 할 일
1. ui-verifier 지적 반영 → 커밋 `fix(AM-1): …`
2. 스크린샷 `docs/산출물/screens/AM-1-*.png` (SC-04·07·11·12·13·22·23·24, 라이트·다크 데스크톱 + 다크 모바일) → 06 화면설계서 각 SC 절에 AM-1 표 추가
3. `/pr-review` (reviewer·verifier, PR 본문 `Roadmap: AM-1`·`Closes #243`, tailwindMigration.spec.js 공통 → @JoonseobKim 멘션), 완료 표시(로드맵·WBS·간트 실제 날짜, spec DONE)

## 막힌 점 / 결정 필요
- 없음. 참고: 데모 DB `vibenote_demo`는 MySQL 권한이 없어 개발 DB에 테스트 회원(am1a·am1b @example.com)을 만들었다

## 주의
- 바뀐 겉모양(에이전트 보고): 행 안 삭제 버튼 빨간 테두리 → secondary·danger, 카드가 BaseCard(그림자), 제목 1.1em → text-lg, "복습에 추가" primary 테두리 → secondary(카드 상세 공통 화면에도 보임)
- MermaidDiagram 안쪽 SVG 다크는 범위 밖(지금 쓰는 화면 없음, F-21b)
- 📋 12-04 확장 계획 인수인계 `docs/점검/2026-12-04-확장계획.md` (미커밋, AM-1 PR에 넣지 않는다. AM-1 머지 뒤 계획 반영 PR `feature/PL-1-expansion-plan`에서 커밋, 1부 1.6절 순서)
- 📥 EV-2 v2 점수는 EV-3(12/15~12/16) · 12/06 /progress, 12/08 중간 점검
