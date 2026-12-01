# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 09:34 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-26b-ts-react-structure

## 현재 기능

**F-26b ① TS·React 구조** · spec `docs/specs/F-26b-ts-react-structure.md` APPROVED · 브랜치 `feature/F-26b-ts-react-structure` · 로드맵 12/02~12/08 · `/implement` 진행 중

## 진행
- ✅ spec 승인 커밋·push (4b32e18), #108·#121 범위 댓글
- 🔨 AC2·AC4(토크나이저, 미커밋): `JsTokenizer`에 `Mode`(JS·TS·TSX, `Mode.ofPath`, Vue는 `readScriptBlocks`의 lang)·`Closer`(TOP·TEMPLATE·JSX)·`jsxStart`·`jsxElement`·`container`·`attributeValue`·`synthetic` 추가. JSX 요소 → `( 0 , ( 식 ) , … )` 토큰(태그·텍스트·속성 문자열 버림). 테스트 `js/JsTokenizerTsTest`(AC1·AC2·AC4) 새로 씀, 기존 `JsTokenizerTest`의 Vue TS PARSE_ERROR 테스트를 `AC5_vue의_script_lang_속성은_이름이_lang일_때만_본다`로 바꿈. verifier로 `com.vibenote.analysis.structure.*` 실행 중(결과 미확인)

## 바로 다음 할 일
1. `./gradlew test --tests "com.vibenote.analysis.structure.*"` 결과 확인 → 실패 고친 뒤 `feat(F-26b): AC2·AC4 TS·JSX 토크나이저` 커밋·push
2. `js/JsModuleReaderTsTest` 새로: AC1 타입만 import(`import type`, `export type … from`, 모두 `type`인 `{ type A }`) 간선 없음, AC3 `SUFFIXES` = "", .ts, .tsx, .js, .jsx, .mjs, .vue, /index.ts, /index.tsx, /index.js, /index.jsx + `./util.js`→`util.ts`, AC12 템플릿 `${import('./x')}`. 구현: `JsImport`에 `typeOnly`, `JsModuleReader.readImport`·`readExportFrom`·`readSpecifiers`(type 수식어), `readImports`가 TEMPLATE `parts()`로 재귀, `CODE_EXTENSIONS`에 ts·tsx·jsx
3. 그다음 AC5 `TsTypeEraser`(spec 5.2) → `StructureAnalyzer` JS 확장자에 ts·tsx·jsx → AC6 `ImportanceRanker`

## 막힌 점 / 결정 필요
- 없음. spec 5.1의 "속성 문자열은 STRING 토큰"은 구현에서 버리는 쪽으로 바꿈 → spec 5.1 문구를 커밋 때 고친다

## 주의
- 마이그레이션 없음. fixture는 합성 코드만 (eval DS-02-09·10 금지)
- JS 모드도 JSX를 읽는다(식 자리 `<`만). 기존 F-21a 토크나이저 테스트가 회귀 기준
