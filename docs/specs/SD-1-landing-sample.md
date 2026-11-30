# SD-1 랜딩용 샘플 분석 데이터 (B LP-1용)

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #279) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | SD-1 (로드맵 트랙 1 분석·프로젝트, 11/30 (계획 12/01), 넘겨주기 A→B 11/30) |
| 우선순위 | T0 (LP-1 랜딩 SC-01의 입력) |
| 영역 오너 | A 김동환 (sample.json·변환 스크립트·러너) / 쓰는 쪽 B 김준섭 (LP-1 `frontend/src/views/landing/`) |
| 관련 필수 요구사항 | NF-01(처음 온 사용자가 안내 없이 가입·분석까지), 명세서 "생성형 AI 활용" 시연. 결정로그 11-27 "랜딩 SC-01 결정 3개 + SD-1 합의", 11-30 일정 재조정 |
| 의존 spec | E-1(평가 러너 `promptEval -Pstage=all`), F-21a(구조 그래프 `StructureAnalyzer`), F-06·F-08·F-14(개요·파일·개념·퀴즈 응답 모양) |
| 관련 이슈 | 없음 |
| 승인 | 김동환 2026-11-30 |

## 1. 목적

랜딩(SC-01) 2절 "샘플 분석 미리보기"는 서버를 부르지 않고 FE 고정 JSON으로 그린다 (시연 중 실패 없음, 결정로그 11-27). 이 spec은 그 JSON(`frontend/src/views/landing/sample.json`)을 **demo 분할 DS-02-04**(mybatis/spring-boot-starter의 xml 샘플, Apache-2.0)의 **실제 GMS 분석 결과**로 만들고, 다시 만들 수 있게 변환 스크립트와 형식 검사를 함께 둔다.
B는 이 JSON 하나로 수준 탭(입문·주니어·숙련) 설명 차이, 코드 줄 형광펜과 연결된 개념 카드 2~3장, 퀴즈 1문항, 코드 지도(구조 그래프)를 그린다. 각 조각은 분석 API 응답과 같은 필드 이름을 써서 B가 기존 컴포넌트(`CodeViewer`·`StructureGraph` 등)에 그대로 넘길 수 있게 한다.

만드는 순서 (11-30 사용자 선택):

1. `node scripts/landing-sample.mjs fetch`: GitHub에서 DS-02-04 폴더를 커밋 `d50a965c`로 받아 `.harness/landing/DS-02-04/`에 풀고 `.harness/prompt-eval/repos/DS-02-04.zip`을 만든다 (LLM 없음)
2. **사람이 요청하면** `prompt-evaluator`가 `LLM_PROVIDER=gms ./gradlew promptEval -Pstage=all -Plevel=all -Pflows=0 -Pfixture=.harness/prompt-eval/repos/DS-02-04.zip`(저장소 루트 기준 경로)을 1회 돌린다 (예상 호출 수를 먼저 알리고 확인받는다. 이 저장소에는 컨트롤러가 없어 흐름은 원래 `NO_API`). 보고서에는 이번에 더하는 `structure`(코드로 계산한 구조 그래프, LLM 없음)가 들어 있다
3. `node scripts/landing-sample.mjs build --report <보고서> --files <경로,경로[,경로]> --out .harness/landing/sample.draft.json`: 보고서 + 받은 원문으로 초안을 만든다
4. Claude가 초안을 다듬고(문장 다듬기·길이 줄이기만, 사실을 새로 만들지 않음) 사람이 확인한 뒤 `frontend/src/views/landing/sample.json`으로 고정한다
5. `node scripts/landing-sample.mjs check frontend/src/views/landing/sample.json`이 형식을 검사한다 (하네스 테스트가 CI에서 같은 검사를 돌린다)

보여 줄 파일은 **`SampleXmlApplication.java` → `mapper/CityMapper.java` → `resources/…/mapper/CityMapper.xml`** 세 개다 (11-30 사용자 선택, GMS 1차 결과를 보고 정함). 처음 기본값이던 Hotel 쪽(`HotelMapper.java`·`HotelMapper.xml`)에는 개념이 하나도 걸리지 않았고, City 쪽에는 Mapper 인터페이스↔XML(namespace)·`#{}`와 `${}` 개념이 걸리며 코드 지도에 MYBATIS 연결이 보인다 (최종 개념 3개: 스프링 부트 자동 구성·Mapper↔XML·`#{}`와 `${}`. DI는 CityDao.java에 걸려 빠졌다). 앱(`run()`)은 CityMapper가 아니라 CityDao·HotelMapper를 부른다.

한 수준이 GMS 일시 오류로 비면 그 수준만 `-Plevel=<수준>`으로 다시 돌리고 `build --report <1차> --report <다시 돌린 것>`으로 합친다 (뒤 보고서의 수준이 앞 것을 덮는다, `mergeReports`). 11-30 1차 실행에서 JUNIOR 개념 단계가 `GMS RestClientException`으로 실패해 JUNIOR만 다시 돌린다.

## 2. 수용 기준 (Acceptance Criteria)

> 하네스 테스트 이름: `AC2 build는 …` 꼴. BE 테스트: `SD1_AC1_…()`.

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | mock LLM과 작은 ZIP fixture로 | 러너를 `-Pstage=all`로 돌리면 | 보고서 최상위에 `structure`가 있다. 선별 파일로 `StructureAnalyzer.analyze`를 부른 결과와 같고(`nodes`·`edges`·`unresolved`·잘림 표시), 노드마다 `path`가 있다. `-Pstage=overview`처럼 다른 단계만 돌려도 같다 (LLM 호출 수는 늘지 않는다) |
| AC2 | demo 보고서 + 받은 원문 폴더 + 파일 2~3개 경로로 | `build`를 돌리면 | 3절 모양의 초안을 쓴다. `files[].content`는 원문 그대로이고, `headerLines`는 맨 위 라이선스 주석이 끝나는 줄 번호다(주석이 없으면 0). 파일 ID는 `structure.nodes`의 경로 순서로 1부터 다시 매기고, `files`·`levels.*.files`·`concepts.items[].fileId`·`readingOrder[].fileId`·`edges`가 모두 같은 ID를 쓴다 |
| AC3 | 보고서의 `split`이 `demo`가 아니면 (`eval`·`dev`·`unknown`) | `build`를 돌리면 | 아무 파일도 쓰지 않고 exit 1과 "demo 분할만 쓸 수 있다 (CLAUDE.md 절대 규칙 11)"를 출력한다 |
| AC4 | 보고서의 세 수준 결과로 | `build`를 돌리면 | `levels`에 `BEGINNER`·`JUNIOR`·`SENIOR`가 모두 있고, 수준마다 `overview`와 보여 줄 파일 각각의 `role`·`summary`가 있다. 한 수준이라도 개요나 보여 줄 파일 설명이 비면(실패·`skipped`) exit 1과 빠진 수준·파일을 출력한다 |
| AC5 | JUNIOR 결과의 개념 중 | `build`를 돌리면 | 시드 카드(`draft: false`)이고, 보여 줄 파일에 걸리고, `lineHint`가 그 파일의 `headerLines` 뒤 ~ 마지막 줄 안인 것만 `concepts.items` 후보로 남긴다. 버린 개념은 이유(초안 카드·다른 파일·범위 밖)와 함께 출력한다. 남은 후보가 2개 미만이면 exit 1 |
| AC6 | JUNIOR 결과의 퀴즈로 | `build`를 돌리면 | 문항을 모두 `quizCandidates`에 옮긴다 (`question`·`choices` 4개·`answerIndex`·`explanation`·관련 개념). 최종 파일에는 사람이 고른 1문항만 `quiz`로 남긴다 |
| AC7 | 고정한 `sample.json`을 | `check`로 검사하면 | 통과한다: `source.dataset`이 `DS-02-04`이고 `datasets.json`의 split이 `demo`, `files` 2~3개, 세 수준 모두 모든 보여 줄 파일 설명이 있음, `concepts.items` 2~3개이고 각 `fileId`가 `files`에 있고 `lineHint`가 `headerLines` 뒤 줄 범위 안, 개념 이름이 시드 카드(`data/seed/concepts`, `R__seed_concepts.sql`의 원본)에 있음, `quiz` 1문항(보기 4개, `answerIndex` 0~3, 해설 있음), `structure.nodes`에 보여 줄 파일이 모두 있고 `edges`의 `from`·`to`가 노드 ID, `readingOrder[].fileId`가 노드 ID, `quizCandidates`가 없음 |
| AC8 | 위 조건 중 하나를 어긴 JSON을 | `check`로 검사하면 | exit 1과 어긴 위치(`levels.SENIOR.files[1].summary 없음` 꼴)를 모두 출력한다 |
| AC9 | 루트 `NOTICE`에 | | DS-02-04 항목이 있다: 저장소·경로·커밋, Apache-2.0, 원본 NOTICE 문구("MyBatis Spring Boot / Copyright 2015-2023 / This product includes software developed by The MyBatis Team"), 바꾼 점(원문 3개 발췌 + 바이브노트 분석 결과 추가). `check`가 `NOTICE`에 `DS-02-04`가 있는지도 본다 |

## 3. API 계약 (FE 고정 JSON, 서버 API 없음)

`frontend/src/views/landing/sample.json` (A 소유, CODEOWNERS 166행). B는 import만 하고 고치지 않는다. 고칠 것이 있으면 A에게 이슈나 PR 코멘트로 알린다. `version`이 바뀌면 모양이 바뀐 것이다.

```json
{
  "version": 1,
  "source": {
    "dataset": "DS-02-04",
    "repo": "mybatis/spring-boot-starter",
    "path": "mybatis-spring-boot-samples/mybatis-spring-boot-sample-xml",
    "commit": "d50a965cfbcd2a284039b896c7c492fa331f9708",
    "url": "https://github.com/mybatis/spring-boot-starter/tree/d50a965cfbcd2a284039b896c7c492fa331f9708/mybatis-spring-boot-samples/mybatis-spring-boot-sample-xml",
    "license": "Apache-2.0",
    "attribution": "MyBatis Spring Boot · Copyright 2015-2023 The MyBatis Team · Apache License 2.0",
    "generatedBy": { "provider": "gms", "model": "(보고서 model 값)", "date": "2026-12-01", "curated": true }
  },
  "projectName": "mybatis-spring-boot-sample-xml",
  "files": [
    {
      "id": 7,
      "path": "src/main/java/sample/mybatis/xml/mapper/HotelMapper.java",
      "layer": "mapper",
      "headerLines": 15,
      "content": "/*\n *    Copyright 2015-2022 the original author or authors.\n ...\n@Mapper\npublic interface HotelMapper {\n\n  Hotel selectByCityId(int cityId);\n\n}\n"
    }
  ],
  "levels": {
    "BEGINNER": {
      "overview": {
        "summary": "(개요 요약, 입문 눈높이)",
        "techStack": ["Spring Boot", "MyBatis", "H2"],
        "layers": [{ "layer": "mapper", "role": "(레이어 역할)" }],
        "readingOrder": [{ "fileId": 1, "path": "src/main/java/sample/mybatis/xml/SampleXmlApplication.java", "reason": "(이유)" }],
        "apis": []
      },
      "files": [{ "id": 7, "role": "(한 줄 역할)", "summary": "(파일 설명)" }]
    },
    "JUNIOR": { "overview": { "…": "…" }, "files": [] },
    "SENIOR": { "overview": { "…": "…" }, "files": [] }
  },
  "concepts": {
    "items": [
      {
        "concept": { "name": "Mapper 인터페이스와 XML 매퍼", "category": "mybatis", "difficulty": "JUNIOR", "summary": "(시드 카드 한 줄 요약)" },
        "fileId": 7,
        "filePath": "src/main/java/sample/mybatis/xml/mapper/HotelMapper.java",
        "lineHint": "L25-L30",
        "contextNote": "(이 코드에서 쓰인 방식)"
      }
    ],
    "pendingCount": 0
  },
  "quiz": {
    "no": 1,
    "question": "(질문)",
    "choices": ["(1)", "(2)", "(3)", "(4)"],
    "answerIndex": 2,
    "explanation": "(해설)",
    "concept": { "name": "Mapper 인터페이스와 XML 매퍼", "category": "mybatis", "difficulty": "JUNIOR", "summary": "…" }
  },
  "structure": {
    "nodes": [{ "fileId": 7, "path": "src/main/java/sample/mybatis/xml/mapper/HotelMapper.java", "name": "HotelMapper.java", "layer": "mapper", "role": "(JUNIOR role)" }],
    "edges": [{ "from": 7, "to": 8, "type": "MYBATIS", "line": 26 }],
    "edgesTruncated": false,
    "unresolved": [],
    "unresolvedTruncated": false
  }
}
```

필드와 원래 응답의 관계 (B가 그대로 넘길 곳):

| JSON | 원래 응답 | B가 쓰는 곳 (예) |
|---|---|---|
| `files[]` + `levels.<L>.files[]`(같은 `id`) | `AnalysisFileResponse` (`content`·`layer`·`path` + 수준별 `role`·`summary`) | `CodeViewer`의 `content` |
| `concepts.items[].lineHint` | `AnalysisConceptItem.lineHint` (`L12` 또는 `L12-L30`) | `CodeViewer`의 `highlight` `{ start, end }` (형광펜) |
| `levels.<L>.overview` | `AnalysisOverview` | 수준 탭 |
| `structure` | `AnalysisStructureResponse` (`StructureNode.role`은 JUNIOR 값) | `StructureGraph` (코드 지도) |
| `quiz` | `QuizResultItem`의 `no`·`question`·`choices`·`answerIndex`·`explanation`·`concept` (풀이 필드 없음) | FE에서 바로 채점 |

- `concept`에는 `id`·`avgRating`·`wishCount`가 없다. 시연 DB의 카드 ID는 시드 순서에 따라 달라질 수 있어서 넣지 않는다. 카드로 가는 링크는 B가 정한다 (예: `/concepts?keyword=<name>`).
- **출처 표시 (B 확인)**: 루트 NOTICE는 화면에 보이지 않으므로 랜딩 샘플 절에 `source.attribution`과 `source.url`(원본 링크)을 보여 준다 (Apache-2.0 4(d), reviewer 권장).
- `structure.edges`의 MYBATIS 연결 `line`은 `MyBatisXmlReader`가 넣는 고정값 1이다. 이 줄로 형광펜을 칠하면 머리 주석에 걸리므로 쓰지 않는다.
- `headerLines`: 원문의 라이선스 주석은 지우지 않는다 (Apache-2.0 4(c)). B는 1~`headerLines`줄을 접거나 그 다음 줄부터 보여 줄 수 있다. `lineHint`는 항상 원문 줄 번호다.
- 개념과 퀴즈는 수준마다 따로 두지 않는다 (JUNIOR 결과에서 고름, 11-30 사용자 선택). 수준 탭이 바꾸는 것은 개요와 파일 설명이다.

## 4. DB 변경

- 없음 (Flyway 없음, 서버 API 없음)

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | 없음 (랜딩 화면은 LP-1, B) |
| 파일 | `frontend/src/views/landing/sample.json` (A) — 이 spec에서 만드는 유일한 FE 파일 |
| 상태별 UI | 해당 없음 (고정 데이터라 로딩·에러 없음) |

## 6. LLM

| 항목 | 내용 |
|---|---|
| 파이프라인 단계 | 러너 `all`(overview·file·concept·quiz. flow는 `-Pflows=0`이고 이 저장소는 원래 `NO_API`) × 세 수준. 앱 프롬프트·파서 그대로, 프롬프트를 바꾸지 않는다 |
| 호출 | 사람 요청 + `prompt-evaluator`만 (절대 규칙 6). 예상 약 15~20회 (수준마다 개요 1 + 파일 묶음 + 개념 1 + 퀴즈 1), 러너가 먼저 출력한 수를 사람에게 보이고 확인받는다 |
| 데이터 | DS-02-04 (`split: demo`, Apache-2.0). eval 데이터를 쓰지 않는다 (절대 규칙 11). `build`·`check`가 split을 확인한다 |
| 결과 보관 | 보고서 `.harness/prompt-eval/<시각>-DS-02-04-all.json`(커밋하지 않음). 고정한 결과는 `sample.json`만 커밋 |
| Mock fixture | 바꾸지 않는다. AC1은 기존 러너 테스트 fixture(작은 ZIP + mock LLM)로 검사한다 |
| 다듬기 | 맞춤법·어색한 문장·길이만 고친다. 코드에 없는 사실, 모델이 말하지 않은 내용은 더하지 않는다. 다듬기 전 초안과의 차이는 PR 설명에 요약한다 |

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1 | `backend/src/test/java/com/vibenote/prompteval/EvalPipelineTest#SD1_AC1_보고서에_structure가_있다()` (`SD1_` 접두어로 같은 클래스의 E-1 AC와 구분) | 통합 (Testcontainers, mock LLM) |
| AC2~AC6 | `scripts/test/landing-sample.test.mjs` — 합성 보고서(dev 값을 쓰지 않고 테스트 안에서 만든 3파일 미니 저장소) + 임시 폴더 | `node --test` |
| AC7·AC9 | `scripts/test/landing-sample.test.mjs#AC7 커밋된 sample.json이 check를 통과한다` (저장소의 실제 파일 검사) | `node --test` (CI 하네스 job) |
| AC8 | 같은 파일, 깨진 JSON 여러 벌 | `node --test` |
| fetch | 네트워크를 쓰므로 단위 테스트하지 않는다. 경로 계산·ZIP 이름만 테스트 | `node --test` |

## 8. 범위 밖

- 랜딩 화면·컴포넌트·라우트·스크롤 연출 (LP-1·U-1d, B)
- 흐름 재생 샘플 (이 저장소에는 API가 없다. 필요하면 B가 LP-1 spec에서 요청하고 다른 demo 저장소를 따로 정한다)
- 수준별 개념·퀴즈, 퀴즈 여러 문항
- "이해한 영역이 밝아짐"(학습 진도와 연결한 코드 지도) 데이터
- 프롬프트 개선(F-27b v2). v2가 머지된 뒤 다시 만들지는 그때 정한다 (같은 절차로 다시 만들 수 있다)
- 시연 DB(DS-09)에 DS-02-04 분석을 넣는 일

## 9. 결정 필요

- (B 확인) 3절 모양이 LP-1에 충분한지. PR에서 @JoonseobKim에게 확인을 받는다. 12/01 넘겨준 뒤에 모양이 바뀌면 `version`을 올리고 결정로그에 남긴다

## 10. 구현 체크리스트

- [x] 브랜치 `feature/SD-1-landing-sample`
- [x] AC별 실패 테스트 작성 (red 확인). AC1·mergeReports·AC7은 red 확인, AC2~AC8 첫 묶음은 라이브러리를 먼저 써 red를 따로 보지 못함
- [x] 러너 보고서 `structure` (AC1). `StructureService.analyze(analyzer, files, apis, budget)` 정적 메서드로 빼 서비스와 러너가 같은 경로
- [x] `scripts/landing-sample.mjs` fetch·build·check (AC2~AC8, `scripts/lib/landing-sample.mjs`). fetch는 하위 폴더만 푼다 (저장소의 일본어 경로를 Windows bsdtar가 못 풂). 러너는 mock 공급자를 받지 않아 실데이터 끝까지 확인은 GMS 실행 때
- [x] GMS 러너: 1차(prompt-evaluator, 17회) + JUNIOR 재실행(사람이 직접, 6회. prompt-evaluator 명령이 권한 검사에 막힘)
- [x] 초안 다듬기 → `sample.json` 고정 (AC7). 개념 3개(스프링 부트 자동 구성·Mapper↔XML·#{}와 ${}), 퀴즈 #{id} 1문항, 틀린 문장만 지움 (PR 설명에 내역). 사람 확인은 PR에서
- [x] 루트 `NOTICE` DS-02-04 항목 (AC9)
- [x] 산출물: `09-데이터셋.md` DS-02-04 사용처, `08-외부API-생성형AI-활용.md` 1.2 표 SD-1 행, `06-화면설계서.md` SC-01 SD-1 참조
- [x] reviewer 지적 사항 반영 (반드시 수정 2·권장 7)
- [x] PR CI 초록 (@JoonseobKim 멘션: 쓰는 쪽 확인), Codex ✅ 1c6b651
- [x] 상태 DONE (PR #279)
