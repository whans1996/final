# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-09 22:09 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/O-1a-deploy

## 현재 기능
O-1a 시험 배포 **시작 전** (12/10~12/11, 브랜치 `feature/O-1a-deploy` 만들어 둠, spec 없음) · 직전 WP-11 Q&A·검색은 PR② #444 12/09 머지로 끝남

## 진행 상태
- [x] WP-11: PR① #442·PR② #444 머지 (12/09, 로드맵 끝 12/09와 일치해 날짜 정정 필요 없음). 원격 `feature/WP-11-code-qa`는 삭제됨
- [ ] O-1a spec (`/spec O-1a`)
- [ ] O-1a 구현·배포

## 바로 다음 할 일
1. `/clear` → `/pickup`(Opus/high) → `git switch feature/O-1a-deploy && git merge origin/develop` → `/spec O-1a`. 범위는 `docs/로드맵.md` 34행 O-1a, `docs/specs/WP-2-deploy-base.md` "받는 쪽", `deploy/` 문서
2. 사람 준비 확인(12/10 오전): GCP e2-medium·고정 IP·방화벽 80·443, DuckDNS 이름, 봇 계정 fine-grained 토큰, Gemini 예산 알림, 초대 코드 받을 사람 (`docs/점검/2026-12-04-확장계획.md` 1.8절)
3. O-1a 안에서 #340 `Content-Disposition` 노출 헤더, #391 Ollama 폴백 여부, 분석 1회 실측(#443 후보 검색 응답 시간), #446 재시작 때 PENDING 질문 정리, #445(WP-11 Codex P2) 확인
4. O-1a PR은 넘겨주기 주는 쪽: 시험 배포 주소·초대 코드 안내를 `handoff` 이슈로 @JoonseobKim에게 (12/11)

## 막힌 점
없음 (사람 준비물이 12/10 오전까지 안 되면 O-1a 막힘)

## 주의
- `roadmap.mjs --next --after WP-11`은 같은 트랙 WP-14(12/14)를 내지만, 날짜순 다음은 O-1a(12/10~12/11)라 O-1a를 먼저 한다
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다 (미추적으로 둠)
- B 영역 spec `docs/specs/WP-13b-social-settings.md`의 "O-1a, 12/12~13" 문구는 고치지 않았다 (#444 본문에서 알림)
- 이 브랜치 첫 커밋은 NOW·작업로그만이다. push는 포그라운드로
