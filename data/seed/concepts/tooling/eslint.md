---
name: ESLint 설정과 규칙
category: tooling
difficulty: BEGINNER
reference: https://eslint.org/docs/latest/use/configure/configuration-files
ncs: 2001020233_23v5, 2001020214_23v6, 2001020217_23v6
---

## summary

ESLint는 정해 둔 규칙에 맞지 않는 코드를 찾아 알려 주는 도구다. `eslint.config.js`(flat config)에 설정 객체 배열을 두고, `files`로 대상 파일을, `rules`로 켤 규칙과 심각도를 정한다.

## body

## 핵심
- 설정 파일 이름은 `eslint.config.js`·`eslint.config.mjs`·`eslint.config.cjs`이고, `eslint.config.ts`는 추가 설정이 있어야 쓸 수 있다.
- 설정 파일은 `defineConfig([...])`로 설정 객체 배열을 내보낸다. 객체마다 `files`·`ignores`·`rules`·`languageOptions`·`plugins`·`extends` 같은 속성을 둔다.
- 규칙 심각도는 `"off"`·`"warn"`·`"error"`다. 옵션이 있는 규칙은 `semi: ["error", "never"]`처럼 배열 첫 칸에 심각도, 그 뒤에 옵션을 둔다.
- `files`가 없는 객체는 기본 대상(`**/*.js`·`**/*.cjs`·`**/*.mjs`)에 적용된다. 다른 확장자는 `"**/*.ts"`처럼 `files`에 넣어야 검사한다.
- 한 파일에 여러 객체가 맞으면 합쳐지고, 충돌하는 설정은 배열에서 뒤에 있는 객체가 이긴다.

## 주의
- `files` 없이 `ignores`만 적은 객체는 사실상 모든 파일에 적용된다. `ignores`를 쓸 때는 `files`도 함께 적기를 권한다.
- `ignores` 말고 다른 속성이 없는 객체는 전역 무시가 된다. `dist/` 같은 빌드 결과는 `globalIgnores(["dist/"])`로 드러나게 빼는 편이 좋다.
- `js/all`은 ESLint의 마이너·메이저 버전마다 바뀌므로 문서가 운영용으로 권하지 않는다. 보통 `js/recommended`에서 출발한다.

## summary-beginner

ESLint는 글을 내기 전에 맞춤법 검사기를 돌리듯, 코드에서 규칙에 어긋난 곳을 찾아 알려 주는 도구예요. 어떤 규칙을 얼마나 엄하게 볼지는 `eslint.config.js` 파일에 적어요.

## summary-junior

`eslint.config.js`에서 `defineConfig([...])`로 설정 객체 배열을 내보낸다. 객체마다 `files`·`ignores`로 대상을 고르고, `rules`에 규칙 이름과 `"off"`·`"warn"`·`"error"` 심각도를 적는다.

## summary-senior

flat config는 설정을 파일 패턴이 붙은 객체 배열 하나로 표현해, 어느 파일에 무엇이 적용되는지를 `files`와 배열 순서로 따라가게 한다. 대신 `files`·`ignores`를 빠뜨리면 적용 범위가 의도보다 넓어지기 쉽다.

## body-beginner

ESLint는 글쓰기의 맞춤법 검사기와 비슷해요. 검사기가 틀린 글자에 밑줄을 긋듯, ESLint는 규칙에 맞지 않는 코드 줄을 찾아 알려 줘요. 어떤 규칙을 켤지는 프로젝트 폴더의 `eslint.config.js`에 적어요. 규칙 이름 옆에 `"warn"`(경고)이나 `"error"`(오류)를 적어 얼마나 엄하게 볼지 정하고, 끄고 싶으면 `"off"`라고 써요. `files: ["src/**/*.js"]`처럼 검사할 파일을 골라서 폴더마다 다른 규칙을 줄 수도 있어요.

## 용어
- 린트(lint): 정한 규칙에 맞지 않는 코드를 찾아내는 일이에요.
- 규칙(rule): `semi`, `no-console`처럼 검사 항목 하나예요.
- 심각도: 규칙에 걸렸을 때 끄기(`off`)·경고(`warn`)·오류(`error`) 중 무엇으로 볼지예요.
- 설정 객체: `files`·`rules` 같은 속성을 묶은 `{ ... }` 하나예요.
- 포맷터: 들여쓰기·줄바꿈 같은 코드 모양을 자동으로 맞춰 주는 도구예요.

## 언제 보나요
AI가 만든 프로젝트에서 `eslint.config.js`나 `package.json`의 `lint` 스크립트가 보이면 이 도구예요. 보통 코드 모양 맞추기는 포맷터에, 실수 찾기는 ESLint에 맡기면 역할이 겹치지 않아 편해요.

## body-junior

## 순서
1. 명령줄에서 실행하면 ESLint는 검사할 파일이 있는 디렉터리부터 상위 디렉터리로 올라가며 `eslint.config.*` 파일을 찾는다. `--config`(`-c`)를 주면 찾지 않고 그 파일을 쓴다.
2. 기본 대상은 `**/*.js`·`**/*.cjs`·`**/*.mjs`이고, `**/node_modules/`와 `.git/`은 기본으로 무시한다.
3. 파일마다 `files`·`ignores`가 맞는 설정 객체를 모아 합친다. 같은 규칙이 겹치면 뒤 객체의 값이 앞 객체를 덮는다.

## 왜 이 순서인가
가장 가까운 설정 파일을 찾는 방식은 하위 디렉터리가 자기 설정 파일을 가질 수 있게 해 모노레포를 지원하려는 것이다. 배열 앞에 `extends: ["js/recommended"]` 같은 공통 설정을 두고 뒤에 프로젝트 규칙을 두면, 뒤 객체가 덮어쓰므로 `"no-unused-vars": "warn"`처럼 공통 규칙의 심각도를 바꿀 수 있다.

## 주의
- `package.json`에 `"type": "commonjs"`가 있으면 `eslint.config.js`는 `require`·`module.exports` 형식으로 써야 한다.
- `.ts` 파일은 `files`에 `"**/*.ts"` 같은 패턴을 넣어야 검사 대상이 된다. 패턴이 `*`이거나 `/*`·`/**`로 끝나면 확장자 추가로 인정되지 않는다.
- 테스트 파일의 `describe`·`it` 같은 전역 이름은 `languageOptions.globals`에 `"readonly"`로 알려 주면 `no-undef`에 걸리지 않는다.

## body-senior

## 설계 의도
설정 객체마다 `files`·`ignores`로 적용 범위를 직접 적고, 여러 객체가 맞으면 뒤 객체가 이기는 규칙 하나로 합친다. 플러그인도 `import`한 객체를 `plugins`에 이름과 함께 넣으므로, 어떤 규칙이 어디서 왔는지 코드로 따라갈 수 있다. 대가는 범위를 적지 않은 객체가 기본 대상 전체에 적용된다는 점이다.

## 다른 선택지
- 공유 설정(설정 객체나 배열을 내보내는 npm 패키지)을 `extends`에 넣으면 팀 규칙을 여러 저장소에서 같이 쓸 수 있다.
- `basePath: "tests"`로 객체의 기준 디렉터리를 옮기면 그 아래 패턴을 짧게 쓸 수 있다.
- `--config`로 다른 파일을 지정하면 디렉터리 탐색을 건너뛰므로, CI에서 설정을 고정하고 싶을 때 쓸 수 있다.

## 위험
- `ignores`만 있는 객체는 전역 무시지만 `rules`가 같이 있으면 그 객체에만 해당하는 무시가 된다. 속성 하나로 뜻이 바뀌니 전역 제외는 `globalIgnores()`로 쓰는 편이 좋다.
- 코드 안의 설정 주석으로 규칙을 끄는 것을 막으려면 `linterOptions.noInlineConfig: true`를, 쓰이지 않는 비활성화 주석을 잡으려면 `reportUnusedDisableDirectives`를 둔다.

## example

```js
// eslint.config.js
import js from "@eslint/js";
import { defineConfig, globalIgnores } from "eslint/config";

export default defineConfig([
  // 빌드 결과는 어떤 규칙도 보지 않는다 (전역 무시)
  globalIgnores(["dist/"]),

  // 1) 모든 .js: ESLint 권장 규칙에서 출발하고 일부 심각도를 바꾼다
  {
    files: ["**/*.js"],
    plugins: { js },
    extends: ["js/recommended"],
    rules: {
      "no-unused-vars": "warn",
      "no-console": "warn",
    },
  },

  // 2) src 아래 .js에만, 이름이 .config.js로 끝나는 파일은 빼고
  {
    files: ["src/**/*.js"],
    ignores: ["**/*.config.js"],
    rules: {
      "prefer-const": "error",
      semi: ["error", "always"], // [심각도, 옵션]
    },
  },

  // 3) 테스트 파일: 전역 이름을 알려 주고, 1)의 no-console을 뒤에서 끈다
  {
    files: ["tests/**/*.js"],
    languageOptions: {
      globals: { describe: "readonly", it: "readonly" },
    },
    rules: {
      "no-console": "off",
    },
  },
]);
```
