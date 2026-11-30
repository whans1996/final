# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-30 09:10 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/SD-1-landing-sample

## 현재 기능

**SD-1 랜딩용 샘플 분석 데이터 (B LP-1용)** · spec `docs/specs/SD-1-landing-sample.md` APPROVED (11-30) · 브랜치 `feature/SD-1-landing-sample` · 로드맵 SD-1 12/01 (B 넘겨주기 12/01)

## 진행

- ✅ AC1 러너 `structure` (5b9725a) · ✅ AC2~AC8 스크립트 + 테스트 (37cc2f8)
- ✅ GMS 1차 (17회, gpt-4.1-mini): `.harness/prompt-eval/20261130-090756-.harness_prompt-eval_repos_DS-02-04.zip-all.json`. JUNIOR 개념 단계만 GMS 오류로 빔
- 🟡 미커밋: `mergeReports`(build `--report` 여러 번) + 테스트, NOTICE DS-02-04(AC9), 09 시연 행, AC7 테스트(red), spec·결정로그 11-30(City 파일·JUNIOR 재실행), fixture 경로 안내
- ⛔ JUNIOR 재실행: prompt-evaluator의 명령이 권한 검사에 막힘 → 사람이 직접 실행 대기

## 바로 다음 할 일

1. 사람이 실행: `cd backend && LLM_PROVIDER=gms ./gradlew promptEval --console=plain -Pstage=all -Plevel=junior -Pflows=0 -Pfixture=.harness/prompt-eval/repos/DS-02-04.zip` (약 6회)
2. `node scripts/landing-sample.mjs build --report .harness/prompt-eval/20261130-090756-.harness_prompt-eval_repos_DS-02-04.zip-all.json --report <JUNIOR 보고서> --files src/main/java/sample/mybatis/xml/SampleXmlApplication.java,src/main/java/sample/mybatis/xml/mapper/CityMapper.java,src/main/resources/sample/mybatis/xml/mapper/CityMapper.xml`
3. 다듬기(틀린 연결 빼기 예: XML→어노테이션 매퍼, 개념 2~3·퀴즈 1, quizCandidates 삭제, curated=true) → `frontend/src/views/landing/sample.json` → `check` → AC7 green → 08 산출물 1.2 표 SD-1 행 → 커밋 → `/pr-review`

## 막힌 점 / 결정 필요
- JUNIOR 재실행 권한 (위 1). B 확인: spec 3절 모양 (PR에서 @JoonseobKim)

## 주의
- `StructureService`(A)에 정적 `analyze()` 추가, 동작 같음. DS-02-04에는 컨트롤러 없음 → 흐름 NO_API
