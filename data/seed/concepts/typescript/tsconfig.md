---
name: tsconfig.json 기본
category: typescript
difficulty: JUNIOR
reference: https://www.typescriptlang.org/tsconfig/
---

## summary

`tsconfig.json`은 그 디렉터리가 TypeScript 프로젝트의 루트임을 나타내고, 컴파일할 파일(`files`·`include`·`exclude`)과 컴파일러 옵션(`compilerOptions`)을 정하는 파일이다. `extends`로 다른 설정을 물려받는다.

## body

## 핵심
- `files`는 포함할 파일의 허용 목록이다. 목록의 파일을 하나라도 찾지 못하면 오류가 난다.
- `include`는 포함할 파일 이름·패턴 배열이다. 기본값은 `files`가 있으면 `[]`, 없으면 `**/*`다. `*`·`?`·`**/` 와일드카드를 쓴다.
- `exclude`는 `include`를 해석할 때 건너뛸 패턴이다. 기본값은 `node_modules`·`bower_components`·`jspm_packages`와 `outDir`이다.
- `extends`는 다른 설정 파일 경로를 받아, 그 설정을 먼저 읽고 현재 파일의 값으로 덮는다.
- `compilerOptions`에는 `target`·`module`·`outDir`·`rootDir`·`sourceMap`·`noEmit` 같은 컴파일 방식을 적고, 생략하면 컴파일러 기본값을 쓴다. `strict` 계열은 `typescript/strict-mode` 카드에서 다룬다.

## 주의
- `exclude`는 `include`가 찾는 파일만 바꾼다. 제외한 파일도 `import`·`types`·`/// <reference`·`files`로 들어오면 컴파일에 포함된다.
- 명령줄에 입력 파일을 주고 `tsc src/index.ts`처럼 실행하면 `tsconfig.json`은 무시된다.
- `extends`한 쪽에 `files`·`include`·`exclude`를 적으면 기반 설정의 값과 합쳐지지 않고 통째로 덮어쓴다.

## summary-beginner

`tsconfig.json`은 TypeScript에게 "이 폴더가 프로젝트예요, 이 파일들을 이런 규칙으로 변환해 주세요"라고 알려 주는 설정표예요. 프로젝트 맨 위 폴더에 둬요.

## summary-junior

`tsc`를 입력 파일 없이 실행하면 현재 디렉터리부터 상위로 `tsconfig.json`을 찾는다. `include`·`exclude`·`files`로 대상을, `compilerOptions`로 `target`·`module`·`outDir` 등을 정하고 `extends`로 기반 설정을 물려받는다.

## summary-senior

설정을 파일 하나로 모으고 `extends`로 공통 기반을 물려받게 해, 프로젝트 설정은 자기만의 선택에 집중하게 한다. 대신 상속 규칙(경로 기준·배열 덮어쓰기)을 모르면 의도와 다른 파일 목록이 만들어지기 쉽다.

## body-beginner

`tsconfig.json`은 요리 레시피 카드와 비슷해요. 어떤 재료(파일)를 쓸지, 어떤 방식으로 조리(변환)할지를 적어 두면, 누가 요리하든 같은 결과가 나와요. 이 파일이 있는 폴더가 TypeScript 프로젝트의 맨 위 폴더가 돼요. `include`에는 변환할 파일을, `exclude`에는 빼고 싶은 파일을 적어요. `compilerOptions`에는 어떤 버전의 JavaScript로 바꿀지, 결과 파일을 어느 폴더에 둘지 같은 규칙을 적어요. 다른 설정 파일을 그대로 가져와 조금만 고쳐 쓰고 싶으면 `extends`를 써요.

## 용어
- 컴파일: TypeScript 코드를 JavaScript 코드로 바꾸는 일이에요.
- tsc: TypeScript 컴파일러를 실행하는 명령이에요.
- 컴파일러 옵션: 어떻게 바꿀지 정하는 세부 규칙이에요.
- 패턴: `src/**/*`처럼 여러 파일을 한 번에 가리키는 표기예요.
- 상속(extends): 다른 설정을 물려받고 필요한 부분만 바꾸는 거예요.

## 언제 보나요
AI가 만든 Vue·React·Node 프로젝트의 맨 위 폴더에서 `tsconfig.json`, `tsconfig.app.json`, `tsconfig.node.json` 같은 파일을 보게 돼요.

## body-junior

## 순서
1. `tsc`를 입력 파일 없이 실행하면 현재 디렉터리에서 시작해 상위 디렉터리로 올라가며 `tsconfig.json`을 찾는다. `--project`(`-p`)로 디렉터리나 설정 파일 경로를 직접 줄 수도 있다.
2. `extends`가 있으면 기반 설정을 먼저 읽고, 현재 파일의 값으로 덮는다. 상대 경로는 그 경로가 적힌 설정 파일 기준으로 해석한다.
3. `files`와 `include`로 파일 목록을 만들고, `include` 결과에서 `exclude` 패턴을 뺀다.
4. 그 파일들이 `import`하는 파일도 프로그램에 들어간다. 그다음 `compilerOptions`대로 검사하고 출력한다.

## 왜 이 순서인가
`exclude`가 3단계에서 `include` 결과에만 적용되므로, 4단계의 `import`로 들어온 파일은 막지 못한다. 테스트 파일을 빌드에서 완전히 빼려면 그 파일을 `import`하는 곳이 없는지도 확인한다.

## 자주 쓰는 compilerOptions
- `outDir`: `.js`(그리고 `.d.ts`·`.js.map`)를 내보낼 디렉터리. 없으면 `.ts` 옆에 생긴다.
- `rootDir`: 출력 디렉터리 구조의 기준. 어떤 파일이 컴파일되는지에는 영향을 주지 않는다.
- `noEmit`: 출력 파일을 만들지 않는다. Babel·swc 같은 다른 도구가 변환을 맡고 TypeScript는 타입 검사와 에디터 지원만 할 때 쓴다.
- `module`: 모듈 시스템. 문서는 번들링할 코드에 `preserve`나 `esnext`를 권한다.

## body-senior

## 설계 의도
`extends`는 기반 설정을 먼저 읽고 현재 파일로 덮는 단순한 규칙이다. 런타임별 기반 설정(`@tsconfig/node12` 같은 tsconfig bases)을 물려받으면 프로젝트 설정은 자기만의 선택에 집중할 수 있다. 대가는 상속 규칙을 알아야 결과를 예측할 수 있다는 점이다. `files`·`include`·`exclude`는 합쳐지지 않고 덮어쓰며, 상대 경로는 그 값이 적힌 파일 기준이고, `references`는 상속되지 않는다.

## 다른 선택지
- JavaScript 프로젝트는 거의 같은 역할에 JavaScript 관련 옵션이 기본으로 켜진 `jsconfig.json`을 쓸 수 있다.
- 파일 수가 적고 고정이면 `files` 허용 목록이, 디렉터리 단위로 늘어나면 `include` 패턴이 맞는다.
- 변환은 번들러에 맡기고 타입 검사만 하려면 `noEmit`을 켠다.

## 위험
- 설정 파일끼리 순환 `extends`는 허용되지 않는다.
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
