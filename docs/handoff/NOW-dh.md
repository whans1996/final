# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-21 14:56 · 작업자: whans1996 · PC: dh-ssafy · 브랜치: feature/REL-1-rehearsal

## 현재 기능

**REL-1 리허설·보고서·발표·제출** (12/21~12/24, 공통) · 브랜치 `feature/REL-1-rehearsal` · PR 없음 · 지금 단계: **재배포 끝 → 사전 분석 ID·흐름 만들기**

## 진행

- [x] 12/21 14:53 VM 재배포 `deploy-1221b`(develop 47af9b9, P0 #560 + UX-8): Flyway 11개 적용 → v77, 세 컨테이너 healthy, 사이트 200. VM 접속은 dh-ssafy에도 gcloud 설치(`gcloud.cmd compute ssh whans@waycode --zone asia-northeast3-c --tunnel-through-iap`, 저장소 `/home/whans/final`). 원래 env는 VM `deploy/.env.bak-1221`
- [x] preflight ⚠️ 2 중 이미지 태그는 오탐 → `deploy/preflight.sh` 정규식이 `deploy-MMDDb` 허용 (4a6acde, `deploy.test.mjs` 새 테스트). VM에는 develop 머지 뒤 반영
- [ ] preflight ⚠️ `SAMPLE_ANALYSIS_IDS` 없음. 시연 계정(회원 7) DONE·공개: **#8 studymate-demo**(흐름 단원 0) · **#9 final develop**(DONE 실행 흐름 1, 흐름 단원 0). #7·#10 비공개. 팀장 minjun 분석 없음(AU-1 AC65 미완)
- [ ] REL-1 리허설 1 · 보고서 · 발표 자료 · 12/23 리허설 2 · 12/24 제출 zip

## 바로 다음 할 일

1. (사람 확인 뒤) VM env에 `SAMPLE_ANALYSIS_IDS=8,9` → `docker compose -f deploy/compose.yml up -d` → `deploy/preflight.sh` (태그 ⚠️만 남아야 함)
2. 시연 계정으로 #8·#9 분석 화면 "흐름 만들기"(`POST /api/analyses/{id}/flow-units`, 실제 LLM) → 흐름 단원 화면(UX-8b) 확인. 랜딩 다섯 칸·메뉴 네 묶음(UX-8c)
3. 확인 항목: 스택에 JPA·H2 없음, 핵심 파일에 auth·security(`ImportanceRanker.choose`), 면접 질문 생성, 퀴즈 FAILED 이유 문구(`quizFailReason`), `PREDICT_NEXT` 문항이 퀴즈·오답 노트에 코드와 함께. #8·#9 재분석 여부 판단
4. 팀장 `minjun`으로 시연 저장소 1회 분석 → `DEMO_TEAM_REPOS` → `up -d` (deploy/README 9절 ③-4)
5. 리허설 1: `DEMO_EMAIL=… DEMO_PASSWORD=… node scripts/demo.mjs --demo --base <배포> --api <배포> --url <시연 저장소> --fallback 8 --finale 9` · 06 화면설계서 재촬영(UX-8 AC49)

## 막힌 점 · 주의

- env·실제 LLM·GitLab push는 사람 확인. 발표 뒤 `DEMO_PASSWORD` 교체
- preflight 수정(공통 파일)은 REL-1 PR에 넣고 @JoonseobKim 멘션
- O-1b 브랜치(PR② 기록 미작성) develop보다 187커밋 뒤. PR②는 REL-1과 함께 정리할지 결정 필요
