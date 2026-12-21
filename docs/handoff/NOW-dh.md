# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-21 14:44 · 작업자: whans1996 · PC: dh-ssafy · 브랜치: feature/REL-1-rehearsal

## 현재 기능

**REL-1 리허설·보고서·발표·제출** (12/21~12/24, 공통) · 브랜치 `feature/REL-1-rehearsal` (develop 47af9b9 합침) · PR 없음 · 지금 단계: **UX-8 포함 재배포 (VM 단계)**
UX-8 세 레인 끝: UX-8c #567 · UX-8a #568 · UX-8b #571 모두 12/21 머지, spec DONE, 레인 작업 트리·레인 NOW 정리 끝(이 브랜치 첫 커밋)

## 진행

- [x] 배포 점검 P0 PR #560 머지 (12/21 10:14, 80fdd28) → `deploy-1221` 태그가 이 커밋. UX-8 전이다
- [x] UX-8 머지 (develop 47af9b9): 새 마이그레이션 **V77** `ux8_flow_units`, `deploy/.env.example`·`compose.yml`에 `ANALYSIS_FULL_FLOWS`·`ANALYSIS_FULL_EXPLAIN`·`FLOW_UNITS_UI`(기본 true)·`JOBS_EXECUTORS_FLOW_THREADS`(4)
- [x] 태그 **`deploy-1221b`** = 47af9b9 push, Actions 배포 이미지 run 50737157028 초록 (12/21 14:44)
- [ ] **VM** (사람, `deploy/README.md` 9절 ①): `cd ~/final && git switch develop && git pull` → `deploy/.env` `IMAGE_TAG=deploy-1221b` → `docker compose -f deploy/compose.yml pull && up -d` → 로그에 V77 적용 → `deploy/preflight.sh` ⚠️ 0
- [ ] REL-1 리허설 1 · 보고서 · 발표 자료 · 12/23 리허설 2 · 12/24 제출 zip

## 바로 다음 할 일

1. VM 재배포 뒤 확인 (https://waycode-app.duckdns.org): 랜딩 다섯 칸·메뉴 네 묶음(UX-8c), 분석 상세 흐름 단원 화면(UX-8b, `FLOW_UNITS_UI=true`). UX-8 전 사전 분석은 흐름이 없거나 `PARTIAL`/`NONE` → 시연 계정(주인)으로 "흐름 만들기"(`POST /api/analyses/{id}/flow-units`, 실제 LLM)로 사전 분석 ①·②에 흐름을 만든다
2. 지난 확인 항목: 분석 상세 스택에 JPA·H2 없음, 핵심 파일에 auth·security 폴더(`ImportanceRanker.choose`), 면접 탭 질문 생성(`InterviewQuestionParser`·`LineRange`), 퀴즈 FAILED 이유별 문구(`quizFailReason`). 시연 분석 #8·#9 재분석 여부 판단
3. 흐름 문항(`PREDICT_NEXT`)이 퀴즈·오답 노트에 코드와 함께 보이는지
4. 리허설 1: `DEMO_EMAIL=… DEMO_PASSWORD=… node scripts/demo.mjs --demo --base <배포> --api <배포> --url <시연 저장소> --fallback <①> --finale <②>` · 06 화면설계서 재촬영(spec UX-8 AC49)

## 막힌 점 · 주의

- VM·`.env`·실제 LLM·GitLab push는 사람. 발표 뒤 `DEMO_PASSWORD` 교체
- O-1b 브랜치 `feature/O-1b-final-deploy`(PR② 기록 미작성)는 develop보다 187커밋 뒤. PR②는 REL-1과 함께 정리할지 결정 필요
- 후속 이슈 #565·#566(캐시 여부, 사람 결정)·#569·#570
