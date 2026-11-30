---
name: package.json과 의존성 버전 범위
category: tooling
difficulty: BEGINNER
reference: https://docs.npmjs.com/cli/v11/configuring-npm/package-json
---

## summary

`package.json`은 npm 프로젝트의 이름·스크립트·의존성을 적는 설정 파일이다. 의존성마다 정확한 버전 대신 `^`·`~`·`1.2.x` 같은 범위를 적을 수 있어, 어떤 버전까지 받아들일지 정한다.

## body

## 핵심
- `scripts`는 이름과 실행할 명령을 짝지은 목록이다. `npm run dev`처럼 부른다.
- `dependencies`는 앱이 돌아갈 때 필요한 패키지, `devDependencies`는 테스트 도구·빌드 도구처럼 개발할 때만 필요한 패키지를 적는다.
- 버전 범위: `1.2.3`은 정확히 그 버전, `>=`·`<`는 비교, `1.2.x`는 1.2.0·1.2.1…(1.3.0 제외), `*`는 아무 버전, `^`는 "호환되는 버전", `~`는 "거의 같은 버전"을 뜻한다.
- `"private": true`면 npm이 이 패키지의 공개 배포를 거부한다.

## 주의
- 테스트 도구나 트랜스파일러를 `dependencies`에 넣지 않는다. 개발용은 `devDependencies`에 둔다.
- `engines`는 기본적으로 권고일 뿐이다. `engine-strict` 설정이 없으면 맞지 않는 Node 버전에서도 설치가 막히지 않는다.
- 범위만 적혀 있으면 설치 시점마다 다른 버전이 깔릴 수 있다. 팀원과 같은 버전을 맞추는 것은 lock 파일의 몫이다.

## summary-beginner

`package.json`은 프론트엔드 프로젝트의 재료 목록이에요. 어떤 도구를 어느 버전쯤으로 쓰는지, `npm run dev` 같은 명령이 무엇을 실행하는지 적혀 있어요.

## summary-junior

`package.json`은 `scripts`·`dependencies`·`devDependencies`·`engines` 등을 담는다. 의존성 값에는 정확한 버전, `^`·`~`·`x` 범위, `||` 조합, git URL, 로컬 경로, dist-tag를 쓸 수 있다.

## summary-senior

`package.json`은 "어떤 범위면 괜찮은가"라는 의도만 적고 실제 설치 버전 고정은 lock 파일에 맡긴다. 범위로 업데이트를 쉽게 받는 대신, 재현성은 lock 파일을 함께 관리해야 얻는다.

## body-beginner

`package.json`은 요리 레시피의 재료 목록과 비슷해요. "밀가루 1kg" 대신 "밀가루 1kg 정도면 돼"처럼, 버전도 딱 하나가 아니라 범위로 적을 수 있어요. 예를 들어 `1.2.x`는 1.2로 시작하는 버전이면 무엇이든 괜찮다는 뜻이에요. 앱이 실제로 돌아갈 때 필요한 재료는 `dependencies`에, 테스트나 빌드처럼 만드는 과정에서만 쓰는 도구는 `devDependencies`에 나눠 적어요. `scripts`에는 자주 쓰는 명령에 별명을 붙여 두고 `npm run 별명`으로 실행해요. Vue 프로젝트를 처음 열었을 때, 그리고 AI가 "이 패키지를 설치하세요"라고 할 때 이 파일이 바뀌는 걸 보게 돼요.

## 용어
- 의존성: 내 프로젝트가 가져다 쓰는 남의 패키지예요.
- 버전 범위: 받아들일 버전의 범위예요. `^`, `~`, `x`, `*` 같은 기호로 적어요.
- 스크립트: `npm run`으로 부르는 명령 별명이에요.

## body-junior

## 필드별 역할
- `name`·`version`: 배포하려면 둘 다 필요하다. `version`은 node-semver가 해석할 수 있어야 한다.
- `scripts`: 생명주기 이벤트나 이름에 명령을 연결한다.
- `dependencies`: 패키지 이름 → 버전 범위·tarball URL·git URL.
- `devDependencies`: 패키지 루트에서 `npm install`이나 `npm link`를 할 때 설치된다.
- `peerDependencies`: 호스트 패키지와의 호환성을 밝힌다. npm v7부터 기본으로 설치되고, v3~v6에서는 경고만 냈다.
- `optionalDependencies`: 설치나 빌드에 실패해도 npm이 계속 진행한다. 코드가 그 패키지가 없는 경우를 처리해야 한다.

## 범위 읽기
- `version1 - version2`는 `>=version1 <=version2`와 같다.
- `range1 || range2`는 둘 중 하나만 만족하면 된다.
- `^`·`~`의 정확한 규칙은 문서가 semver 쪽으로 넘긴다. 업그레이드 범위가 헷갈리면 semver 규칙을 직접 확인한다.

## 주의
- AI가 `npm install 패키지`를 하라고 할 때 테스트 라이브러리라면 `-D`(devDependencies)로 넣는 편이 맞는지 본다.
- `type` 필드는 Node.js가 `.js` 파일을 어떻게 해석할지 정하고, npm 자체는 쓰지 않는다.

## body-senior

## 설계 의도
`package.json`은 정확한 트리 대신 허용 범위를 적어 호환 업데이트를 자연스럽게 받게 한다. 정확한 버전 고정은 lock 파일이 따로 맡는다. 두 역할을 나눈 대가로, 범위만 보고는 실제로 무엇이 깔렸는지 알 수 없다.

## 선택지
- 의존성 출처는 레지스트리 범위만이 아니다. git URL(`#commit-ish`·`#semver:`), GitHub 축약(`user/repo`), tarball URL, 로컬 경로, `npm:` 별칭도 된다. 로컬 경로는 공개 레지스트리에 배포할 패키지에는 쓰지 않는다.
- 호스트 라이브러리와 맞물리는 플러그인이라면 `dependencies` 대신 `peerDependencies`로 호환 범위만 밝힌다. `peerDependenciesMeta`로 선택 사항 표시도 할 수 있다.
- `optionalDependencies`에 같은 이름이 있으면 `dependencies` 항목을 덮는다. 양쪽에 적는 것은 혼란만 만든다.

## 위험
- `engines`는 `engine-strict` 없이는 경고만 낸다. Node 버전을 강제한다고 믿으면 안 된다.
- `private` 없이 두면 실수로 `npm publish`가 될 수 있다. 앱 저장소는 `"private": true`로 막아 두는 편이 안전하다.

## example

```json
{
  "name": "vibenote-frontend",
  "version": "0.1.0",
  "private": true,
  "type": "module",
  "scripts": {
    "dev": "vite",
    "build": "vite build",
    "preview": "vite preview",
    "test": "vitest run"
  },
  "dependencies": {
    "vue": "^3.5.0",
    "vue-router": "^4.4.0",
    "pinia": "~2.2.0"
  },
  "devDependencies": {
    "vite": "^6.0.0",
    "@vitejs/plugin-vue": "^5.2.0",
    "vitest": "2.1.x"
  },
  "engines": {
    "node": ">=20"
  }
}
```
