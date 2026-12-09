# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-09 21:54 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-11-code-qa

## 현재 기능
WP-11 Q&A·검색 **완료 표시까지 끝남** (spec DONE, PR① #442 머지, PR② **#444** CI ✅·Codex ✅ 4fdfe6d (P2 1건 → #446), 사람 머지 대기) · 다음 **O-1a 시험 배포 12/10~12/11** (12-09 사용자 선택으로 12/12~12/13에서 당김)

## 진행 상태
- [x] PR② K2 AC18~AC32, reviewer 반영(4278b90), Codex 1차 P1 반영(7773a16)·P2 → #445, Codex ✅ 7773a16 (재리뷰 2회)
- [x] 완료 표시: spec DONE·10절, 로드맵 WP-11 끝 12/09·O-1a 12/10~12/11·넘겨주기 12/11·공통 일정 12/10, 04 WBS·05 간트, 기획서 224행, WP-2·WP-3 spec, `data/demo/README.md`, 점검 문서 1.8절, 결정로그
- [ ] 사람이 GitHub에서 #444 머지 (상대 PR이 먼저 머지되면 `git merge origin/develop` → push → CI 재확인)
- [ ] O-1a

## 바로 다음 할 일
1. #444 머지 확인 → `/clear` → `/pickup` → O-1a 시작: `git switch develop && git pull` 뒤 `feature/O-1a-deploy` 브랜치, spec 없으면 `/spec O-1a`(Opus/high). 범위는 `docs/로드맵.md` O-1a 행과 `docs/specs/WP-2-deploy-base.md` "받는 쪽"·`deploy/` 문서
2. 사람 준비 확인(12/10 오전): GCP e2-medium·고정 IP·방화벽 80·443, DuckDNS 이름, 봇 계정 fine-grained 토큰, Gemini 예산 알림, 초대 코드 받을 사람 (`docs/점검/2026-12-04-확장계획.md` 1.8절)
3. O-1a 안에서 #340 `Content-Disposition` 노출 헤더, #391 Ollama 폴백 여부, 분석 1회 실측(#443 후보 검색 응답 시간), #446 재시작 때 PENDING 질문 정리
4. O-1a PR은 넘겨주기 주는 쪽: 시험 배포 주소·초대 코드 안내를 `handoff` 이슈로 @JoonseobKim에게 (12/11)

## 막힌 점
없음

## 주의
- `docs/점검/2026-12-04-확장계획.md`는 1.8절 마감일만 고쳤다. `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다
- B 영역 spec `docs/specs/WP-13b-social-settings.md`의 "O-1a, 12/12~13" 문구는 고치지 않았다 (#444 본문에서 알림)
- push는 포그라운드로
