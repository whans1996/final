---
name: package.json과 의존성 버전 범위
category: tooling
difficulty: BEGINNER
reference: https://docs.npmjs.com/cli/v11/configuring-npm/package-json
---

## summary

`package.json`은 배포에 필요한 `name`·`version`, 생명주기마다 실행할 `scripts`, 패키지 이름을 버전 범위에 대응시킨 의존성 목록을 담는 파일이다. 의존성마다 정확한 버전 대신 `^`·`~`·`1.2.x` 같은 범위를 적을 수 있어, 어떤 버전까지 받아들일지 정한다.

## body

## 핵심
- `scripts`는 생명주기 이벤트(키)와 그 시점에 실행할 명령(값)을 짝지은 객체다.
- `dependencies`는 패키지 이름을 버전 범위에 대응시키고, `devDependencies`는 패키지 루트에서 `npm install`이나 `npm link`를 할 때 설치된다.
- 버전 범위는 공백으로 구분한 설명자로 적는다. 예를 들어 모든 1.x 버전과 맞는다면 `^1.0`이나 `1.x`로 표현한다.
- `"private": true`면 npm이 이 패키지의 공개 배포를 거부한다.

## 주의
- `engines`는 기본적으로 권고일 뿐이다. `engine-strict` 설정이 없으면 맞지 않는 Node 버전에서도 설치가 막히지 않는다.
- 범위만 적혀 있으면 설치 시점마다 다른 버전이 깔릴 수 있다. 팀원과 같은 버전을 맞추는 것은 lock 파일의 몫이다.

## summary-beginner

`package.json`은 내 프로젝트가 어떤 패키지를 어느 버전 범위로 쓰는지, 그리고 어떤 명령(`scripts`)을 실행하는지 적어 두는 파일이에요.

## summary-junior

`package.json`은 `scripts`·`dependencies`·`devDependencies`·`engines` 등을 담는다. 의존성 값에는 정확한 버전, `^`·`~`·`x` 범위, `||` 조합, git URL, 로컬 경로, dist-tag를 쓸 수 있다.

## summary-senior

`package.json`은 "어떤 범위면 괜찮은가"라는 의도만 적고 실제 설치 버전 고정은 lock 파일에 맡긴다. 범위로 업데이트를 쉽게 받는 대신, 재현성은 lock 파일을 함께 관리해야 얻는다.

## body-beginner

`package.json`은 요리 레시피의 재료 목록 같은 파일이라고 생각하면 쉬워요. `dependencies`에는 내 프로젝트가 쓰는 패키지 이름과 받아들일 버전 범위를 짝지어 적어요. 버전은 딱 하나가 아니라 범위로 적을 수 있어서, 예를 들어 `1.x`나 `^1.0`은 1.x 버전이면 어느 것이든 맞는다는 뜻이에요. `devDependencies`에 적은 패키지는 프로젝트 폴더에서 `npm install`을 할 때 함께 설치돼요. `scripts`에는 자주 쓰는 명령에 별명을 붙여 두고 `npm run 별명`으로 실행해요. 처음에는 AI가 패키지 설치를 권할 때 그 패키지가 `package.json`의 어느 목록에 추가되는지 확인하는 습관부터 들여 보세요.

## 용어
- 의존성: 패키지 이름과 버전 범위를 짝지어 적은 목록이에요. 버전 대신 git URL이나 tarball URL을 적을 수도 있어요.
- 버전 범위: 받아들일 버전을 적은 문자열이에요. 공백으로 나눈 조건을 여러 개 쓸 수 있어요.
- 스크립트: `npm run`으로 부르는 명령 별명이에요.

## body-junior

## 필드별 역할
- `name`·`version`: 배포하려면 둘 다 필요하다. `version`은 node-semver가 해석할 수 있어야 한다.
- `scripts`: 생명주기 이벤트나 이름에 명령을 연결한다.
- `dependencies`: 패키지 이름 → 버전 범위·tarball URL·git URL.
- `devDependencies`: 패키지 루트에서 `npm install`이나 `npm link`를 할 때 설치된다.
- `peerDependencies`: 호스트 패키지와의 호환성을 밝힌다. npm v7부터 기본으로 설치되고, v3~v6에서는 경고만 냈다.
- `optionalDependencies`: 설치나 빌드에 실패해도 npm이 계속 진행한다. `npm install --omit=optional`로 설치하면 이 의존성들을 빼고 설치한다.

## 범위 읽기
- 호스트 패키지가 semver를 지킨다면 메이저 버전 변경만 호환을 깨므로, 모든 1.x에서 동작하면 `^1.0`이나 `1.x`로 적는다.
- git URL 뒤에 `#semver:^5.0`처럼 붙이면 npm이 원격 저장소에서 그 범위에 맞는 태그·ref를 찾는다.
- `^`·`~`의 정확한 규칙은 문서가 semver 쪽으로 넘긴다. 업그레이드 범위가 헷갈리면 semver 규칙을 직접 확인한다.

## 주의
- AI가 패키지 설치를 권하면, 그 패키지가 `dependencies`와 `devDependencies` 중 어디에 들어가는 게 맞는지 한 번 따져 보는 편이 좋다.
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
