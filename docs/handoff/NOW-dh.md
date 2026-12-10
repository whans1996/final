# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-10 11:06 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/O-1a-deploy

## 현재 기능
**O-1a 시험 배포** (12/10~12/11, 브랜치 `feature/O-1a-deploy`, spec `docs/specs/O-1a-trial-deploy.md` **APPROVED 12-10**) — 흡수 #340·#391·#446·#443·#327
보류: **WP-15 Spring AI·RAG 챗봇** (12/12~12/13, 브랜치 `feature/WP-15-spring-ai-chat`, 로드맵 반영 커밋만 push됨, spec 없음, 이슈 #447)

## 진행 상태
- [x] 사람 배포 (12-10): VM `waycode` asia-northeast3-c, IP 34.158.192.64, `https://waycode-app.duckdns.org`, IAP SSH, develop clone, `deploy-1210`, LLM 임시 mock, 운영자 가입·승격 끝
- [x] spec 초안 (AC1~AC12, 필수 AC1~11 / 나중 AC12), 결정로그 새 행
- [x] spec 승인 (김동환 12-10)
- [ ] `/implement O-1a`

## 바로 다음 할 일
1. `/implement O-1a` (Opus/high): ① `scripts/test/deploy.test.mjs`에 `O1a AC1`(application*.yml `${KEY}` ⊂ compose backend env ∪ 넘기지 않는 키 목록)·`O1a AC2` red → `deploy/compose.yml`에 `GEMINI_API_KEY`·`WORK24_RECRUIT_AUTH_KEY`, `.env.example` ② `CodeQuestionSweepTest` AC7·AC8 → `CodeQuestionMapper.xml`에 오래된 PENDING FAILED + 사용 기록 삭제, `AnalysisRecovery.recover()`·`StuckJobWatchdog.sweep()`에서 호출 ③ AC9 `findFiles` 상한 `qa.candidate-files`=200 ④ AC10 `NcsSyncService.fetchKept()` 전체 마감 `ncs.total-timeout`=100s ⑤ README(develop·IAP·포트 먼저 순서·토큰 만료·mock→gms·남은 일)
2. 새 태그로 VM 업데이트 → AC11 사람 확인 → 김준섭 초대 코드 (넘겨주기 12/11)

## 막힌 점
없음 (GMS 키 대기: AC4·AC12만 영향)

## 주의
- 남은 사람 일: GMS 키 뒤 mock 해제·샘플 분석, 발표 전 DEMO_PASSWORD 교체·토큰 만료 확인, 전날 PC로 백업 복사·복구 연습 (한도 면제 1,16·백업 cron UTC 19:30은 12-10 끝)
- `docs/결정로그.md` 끝 행이 WP-15 브랜치 커밋과 겹쳐 나중에 충돌할 수 있다 (둘 다 맨 아래 추가 → 두 행 모두 남기면 됨)
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다 (미추적)
