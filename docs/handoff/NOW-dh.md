# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-05 14:36 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-2-deploy-base

## 현재 기능

**WP-2 배포 기반** (운영 항목 뺌, 기획서 7.8절 35) · 브랜치 `feature/WP-2-deploy-base` · 이슈 #358 · spec 아직 없음 → `/spec WP-2`
직전: WP-6 수준 설명 PR② #381 머지 12/05 14:35 KST (로드맵 끝 날짜와 같아 일정 수정 없음, #359·#379 닫힘)

## 진행
- ✅ /pickup: develop 최신화(5f224f4e), WP-2 브랜치 생성, 로컬 WP-6 브랜치 삭제
- ⬜ `/spec WP-2` (Opus/high 새 세션)

## 바로 다음 할 일
1. 새 세션(Opus/high)에서 `/spec WP-2`: 로드맵 WP-2 행 = A9 Dockerfile·compose·prod 프로필·Caddy(R23 프록시·보안 헤더), A10 회원 ID 1회 승격·면제(R17), A7 전체 하루 상한·비상 스위치, A4 `/api/auth/*` 제한, A12 mysqldump(VM 밖 복사 R8), N3, N5, N8 해시 중복 제거, P3, R2·R16·R20·R24·R26. 필수 R16·R17·R23. 각 코드 뜻은 `docs/기획서.md` 7.8절, 확장 계획 `docs/점검/2026-12-04-확장계획.md`
2. 넘겨주기 12/06 A→A·B WP-2 배포 프로필·compose·Caddy → O-1a 시험 배포(12/12), B 공통 설정 사용. 12/06 B→A UV-1 토큰 교체 받음
3. 레인 wp4(WP-4 분석 요청, `.claude/worktrees/wp4`)는 NOW·포트 미등록 → 그 폴더 세션에서 `node scripts/lane.mjs init`

## 막힌 점 / 결정 필요
- 없음

## 주의
- 📥 EV-2 v2 점수(B→A) 프롬프트 개선 검토: 로드맵상 EV-3(12/15~16, 동결 뒤 v3)에서 하락 항목(D 수준 구분·B 금지 사실·정답 유일·흐름)을 고친다. 프롬프트 수정 담당은 그때 정함. GMS 키 12/09 만료
- 관리자 `/admin/explanation-reports`(SC-33) 실화면 미확인 (WP-6, local DB에서 ADMIN 승격 필요)
