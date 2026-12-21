# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-21 10:17 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/REL-1-rehearsal

## 현재 기능

**REL-1 리허설·보고서·발표·제출** (12/21~12/24, 공통) · 브랜치 `feature/REL-1-rehearsal` (develop 80fdd28 뒤, 첫 커밋 = #560 작업로그) · PR 없음
같은 PC 레인: UX-8a(`ux-8a`)·UX-8b(`ux-8b`)·UX-8c(`ux-8c`) 진행 중 — 이 브랜치에서 그 파일을 건드리지 않는다

## 진행

- [x] 배포 점검 P0 PR #560 머지 (12/21 10:14 KST, 80fdd28). #556·#557·#558 닫힘, #559 열림(정답 길이 편향만)
- [x] V76 = `quiz_fail_reason`(develop). UX-8a는 이미 V77 사용 중이라 충돌 없음
- [ ] 사람: 새 태그 재배포 → `whans1996/final` 재분석
- [ ] REL-1 리허설 1 · 보고서 · 발표 자료 · 12/23 리허설 2 · 12/24 제출 zip

## 바로 다음 할 일

1. 재배포 뒤 확인: 분석 상세 스택에 JPA·H2가 없는지, 핵심 파일에 auth·security 폴더가 들어가는지(`ImportanceRanker.choose`), 면접 탭 질문이 생기는지(`InterviewQuestionParser`·`LineRange`), 퀴즈 FAILED면 `AnalysisQuizTab.vue` 이유별 문구(`quizFailReason`). 시연 분석 #8·#9 재분석
2. REL-1: `docs/로드맵.md` REL-1 행·`scripts/demo.mjs --demo` 리허설, 보고서(`docs/산출물/`)·발표 자료, 06 재촬영은 UX-8 머지 뒤
3. 발표 뒤 #559 정답 길이: 생성 단계 보기 길이 제약·사람 검수 (측정 `.harness/prompt-eval/len-559-*`, 프롬프트 문장·점검 다시 쓰기는 둘 다 실패로 되돌림)

## 막힌 점 · 주의

- 재배포·VM·`.env`·실제 LLM·GitLab push는 사람. 발표 뒤 `DEMO_PASSWORD` 교체
- 평가용 worktree `scratchpad/qeval-rw`가 남아 있음(가드가 정리를 막아 사람이 지운다)
- 같은 작업 트리에서 Gradle을 동시에 돌리지 않는다
