# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-30 08:48 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/SD-1-landing-sample

## 현재 기능

**SD-1 랜딩용 샘플 분석 데이터 (B LP-1용)** · spec `docs/specs/SD-1-landing-sample.md` APPROVED (11-30) · 브랜치 `feature/SD-1-landing-sample` · 로드맵 SD-1 12/01 (B 넘겨주기 12/01)

## 진행

- ✅ AC1 러너 보고서 `structure` (5b9725a, `StructureService.analyze` 정적 메서드)
- ✅ AC2~AC8 `scripts/landing-sample.mjs` fetch·build·check + `scripts/test/landing-sample.test.mjs` 13개 (37cc2f8)
- ✅ fetch 실행: `.harness/landing/DS-02-04/`(22파일), `.harness/prompt-eval/repos/DS-02-04.zip` (PC마다 다시 fetch, gitignore)
- ⬜ GMS 러너 1회 (사람 요청 대기) → build → 다듬기 → sample.json·NOTICE·AC7 테스트

## 바로 다음 할 일

1. 사람 승인 뒤 prompt-evaluator: `cd backend && LLM_PROVIDER=gms ./gradlew promptEval --console=plain -Pstage=all -Plevel=all -Pflows=0 -Pfixture=../.harness/prompt-eval/repos/DS-02-04.zip` (러너는 mock 공급자를 거부한다)
2. `node scripts/landing-sample.mjs build --report .harness/prompt-eval/<시각>-DS-02-04-all.json --files src/main/java/sample/mybatis/xml/SampleXmlApplication.java,src/main/java/sample/mybatis/xml/mapper/HotelMapper.java,src/main/resources/sample/mybatis/xml/mapper/HotelMapper.xml`
3. 초안 다듬기(개념 2~3·퀴즈 1, quizCandidates 삭제, curated=true) → `frontend/src/views/landing/sample.json` → 루트 NOTICE DS-02-04 → `landing-sample.test.mjs`에 AC7 테스트(커밋된 파일 check) 추가 → 산출물 09·08·06 → `/pr-review`

## 막힌 점 / 결정 필요
- B 확인: spec 3절 모양이 LP-1에 충분한지 (PR에서 @JoonseobKim)

## 주의
- `StructureService`(A, analysis.structure)에 정적 메서드 추가. 동작 같음 (구조 테스트 166개 통과)
- DS-02-04에는 컨트롤러가 없다 → 흐름은 NO_API. 원문 머리 주석: java 15줄, xml 18줄
- 개발 서버 꺼 둠. local DB에 V19 적용, ui 점검용 분석 2건(21·22) 남음
