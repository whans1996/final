---
name: tsconfig.json 기본
category: typescript
difficulty: JUNIOR
reference: https://www.typescriptlang.org/tsconfig/
---

## summary

`tsconfig.json`은 그 디렉터리가 TypeScript 프로젝트의 루트(root)임을 나타내고, 컴파일할 파일(`files`·`include`·`exclude`)과 컴파일러 옵션(`compilerOptions`)을 정하는 파일이다. `extends`에 다른 설정 파일 경로를 적으면 그 기반 설정(base)을 먼저 읽고 현재 파일의 값으로 덮어쓴다.

## body

## 핵심
- `files`는 프로그램에 포함할 파일의 허용 목록(allowlist)이다. 목록의 파일을 하나라도 찾지 못하면 오류(error)가 난다.
- `include`는 프로그램에 포함할 파일 이름·패턴(filenames, patterns) 배열이고, `tsconfig.json`이 있는 디렉터리 기준으로 해석한다. `include`와 `exclude`는 와일드카드 문자(wildcard characters)로 glob 패턴을 만들 수 있다.
- `exclude`는 `include`를 해석할 때(resolving) 건너뛸(skipped) 패턴이다. 기본값은 `node_modules`·`bower_components`·`jspm_packages`와 `outDir`이다.
- `extends`는 상속할(inherit) 다른 설정 파일(configuration) 경로를 받아, 그 기반 파일(base)의 설정을 먼저 읽고 현재 파일의 값으로 덮는다(overridden).
- `compilerOptions`에는 `outDir`·`rootDir`·`sourceMap`·`noEmit` 같은 컴파일러 옵션을 적는다. `strict` 계열은 `typescript/strict-mode` 카드에서 다룬다.

## 주의
- `exclude`는 `include`가 찾는 파일만 바꾼다. 제외한 파일도 `import`·`types`·`/// <reference`·`files`로 들어오면 컴파일에 포함된다.
- `extends`로 상속하는 쪽(inheriting)에 `files`·`include`·`exclude`를 적으면 기반 설정(base)의 값을 덮어쓴다(overwrite).

## summary-beginner

`tsconfig.json`은 TypeScript에게 "이 폴더가 프로젝트예요, 이 파일들을 이런 규칙으로 변환해 주세요"라고 알려 주는 설정표예요. 프로젝트 맨 위 폴더에 둬요.

## summary-junior

`files`는 파일 허용 목록(allowlist), `include`는 포함할 파일 패턴, `exclude`는 `include`를 해석할 때 건너뛸 패턴이다. `compilerOptions`에 `outDir`·`noEmit` 같은 옵션을 적고, `extends`는 기반 설정 파일을 먼저 읽은 뒤 현재 값으로 덮는다.

## summary-senior

설정을 파일 하나로 모으고 `extends`로 공통 기반을 물려받게 해, 프로젝트 설정은 자기만의 선택에 집중하게 한다. 대신 상속 규칙(경로 기준·배열 덮어쓰기)을 모르면 의도와 다른 파일 목록이 만들어지기 쉽다.

## body-beginner

`tsconfig.json`은 요리 레시피 카드와 비슷해요. 어떤 재료(파일)를 쓸지, 어떤 방식으로 조리(변환)할지를 적어 두면, 누가 요리하든 같은 결과가 나와요. 이 파일이 있는 폴더가 TypeScript 프로젝트의 맨 위 폴더가 돼요. `include`에는 프로그램에 넣을 파일 패턴을, `exclude`에는 `include`가 찾은 파일 중 건너뛸 패턴을 적어요. `compilerOptions`에는 결과 `.js` 파일을 내보낼 폴더(`outDir`)나 소스맵 파일을 만들지(`sourceMap`) 같은 규칙을 적어요. `extends`에 다른 설정 파일 경로를 적으면 그 설정을 먼저 불러오고, 이 파일에 적은 값으로 덮어써요.

## 용어
- 컴파일: TypeScript 코드를 JavaScript 코드로 바꾸는 일이에요.
- tsc: TypeScript 컴파일러를 실행하는 명령이에요.
- 컴파일러 옵션: 어떻게 바꿀지 정하는 세부 규칙이에요.
- 패턴: `src/**/*`처럼 여러 파일을 한 번에 가리키는 표기예요.
- 상속(inherit): `extends`로 기반 설정(base)을 물려받고, 바꿀 값만 이 파일에 다시 적는 방식이에요.

## 언제 보나요
AI가 만든 Vue·React·Node 프로젝트의 맨 위 폴더에서 `tsconfig.json`, `tsconfig.app.json`, `tsconfig.node.json` 같은 파일을 보게 돼요.

## body-junior

## 순서
1. `extends`가 있으면 기반 파일(base)의 설정을 먼저 읽고(loaded first), 상속하는 파일(inheriting)의 값으로 덮는다. 설정 파일 안의 상대 경로는 그 경로가 적힌 설정 파일 기준으로 해석한다.
2. `files`와 `include`로 파일 목록을 만들고, `include` 결과에서 `exclude` 패턴을 뺀다.
3. 그 파일들이 `import`하는 파일도 프로그램(program)에 들어간다.

## 왜 이 순서인가
`exclude`가 2단계에서 `include` 결과에만 적용되므로, 3단계의 `import`로 들어온 파일은 막지 못한다. 테스트 파일을 빌드에서 완전히 빼려면 그 파일을 `import`하는 곳이 없는지도 확인한다.

## 자주 쓰는 compilerOptions
- `outDir`: `.js`(그리고 `.d.ts`·`.js.map`)를 내보낼 디렉터리. 원래 소스 파일의 디렉터리 구조(structure)는 그대로 유지된다.
- `rootDir`: 출력 디렉터리 구조의 기준. 어떤 파일이 컴파일되는지에는 영향을 주지 않는다.
- `noEmit`: JavaScript 소스 코드·소스맵·선언 파일(declarations) 같은 컴파일러(compiler) 결과물을 만들지 않는다(emit). Babel·swc 같은 다른 도구가 변환을 맡고 TypeScript는 타입 검사와 에디터 지원만 할 때 쓴다.
- `module`: 모듈 시스템. 문서는 번들링할 코드에 `preserve`나 `esnext`를 권한다.

## body-senior

## 설계 의도
플랫폼(platforms)과 버전별 기준 설정(baselines)은 커뮤니티(community)가 모은 `tsconfig/bases`에 있으니, 이를 물려받고 프로젝트 설정에는 자기만의 선택만 적는 편이 좋다. 대가는 상속 규칙을 알아야 결과를 예측할 수 있다는 점이다. 상속하는 쪽의 `files`·`include`·`exclude`는 기반 설정 값을 덮어쓰고(overwrite), 최상위(top-level) 속성 중 `references`만 상속(inheritance)에서 빠진다(excluded).

## 다른 선택지
- 파일 수가 적고 고정이면 `files` 허용 목록이, 디렉터리 단위로 늘어나면 `include` 패턴이 맞는다.
- Babel·swc 같은 다른 도구가 변환을 맡으면 `noEmit`을 켜고, TypeScript는 에디터 통합(editor integration)과 타입 검사 도구(checker tool)로만 쓸 수 있다.

## 위험
- 설정 파일끼리 순환(circularity) `extends`는 허용되지 않는다.
- `rootDir`는 `include`·`exclude`·`files`와 상호작용하지 않아서, 바꿔도 컴파일 대상은 줄지 않는다. 대상은 `include`·`exclude`·`files`로 정하는 편이 좋다.

## example

```bash
# 프로젝트 루트: tsconfig.base.json(공통) + tsconfig.json(이 프로젝트)
npx tsc                          # 입력 파일 없이: tsconfig.json을 찾아 쓴다
npx tsc -p tsconfig.build.json   # 다른 설정 파일을 직접 지정
npx tsc src/index.ts             # 입력 파일을 주면 tsconfig.json은 무시된다
```

```json
{
  "compilerOptions": {
    "target": "ES2022",
    "module": "esnext",
    "sourceMap": true,
    "removeComments": true,
    "skipLibCheck": true
  }
}
```

```json
{
  "extends": "./tsconfig.base.json",
  "compilerOptions": {
    "outDir": "dist",
    "rootDir": "src"
  },
  "include": ["src/**/*"],
  "exclude": ["**/*.spec.ts"]
}
```
