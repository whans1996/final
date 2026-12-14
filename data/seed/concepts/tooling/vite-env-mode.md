---
name: Vite 환경 변수와 모드 (import.meta.env)
category: tooling
difficulty: JUNIOR
reference: https://vite.dev/guide/env-and-mode
prereq: ES 모듈 (import·export)
ncs: 2001020233_23v5, 2001020214_23v6, 2001020611_25v6
---

## summary

Vite는 `.env` 파일의 값 가운데 `VITE_`로 시작하는 것만 `import.meta.env`로 클라이언트 코드에 넘긴다. 모드(`development`·`production` 등)에 따라 `.env.[mode]` 파일을 골라 읽어 환경별 설정을 나눈다.

## body

## 핵심
- 기본 상수: `import.meta.env.MODE`(현재 모드), `BASE_URL`, `PROD`, `DEV`, `SSR`.
- `VITE_` 접두사가 붙은 변수만 클라이언트에 노출된다. `DB_PASSWORD` 같은 변수는 클라이언트에서 `undefined`다.
- 값은 모두 **문자열**이다. 숫자·불리언은 직접 변환한다.
- `vite`(dev)는 `development` 모드, `vite build`는 `production` 모드가 기본이고 `--mode`로 바꾼다.

## 주의
- **`VITE_` 변수는 빌드 때 클라이언트 번들에 들어간다.** API 키 같은 비밀값을 `VITE_`로 두면 브라우저에서 누구나 볼 수 있다. 비밀값은 백엔드에 둔다.
- `.env.local`·`.env.[mode].local`처럼 `*.local` 파일은 로컬 전용이므로 git에서 제외한다.
- `.env`를 바꾸면 개발 서버를 다시 시작해야 반영된다.

## summary-beginner

Vite 환경 변수는 "개발할 때는 이 주소, 배포할 때는 저 주소"처럼 상황마다 다른 값을 파일로 나눠 두는 방법이에요. 이름이 `VITE_`로 시작하는 값만 화면 코드에서 꺼내 쓸 수 있어요.

## summary-junior

Vite는 `.env`·`.env.local`·`.env.[mode]`·`.env.[mode].local`을 읽고 `VITE_` 접두사 변수만 `import.meta.env`에 문자열로 넣는다. 모드는 dev가 `development`, build가 `production`이고 `--mode`로 바꾼다.

## summary-senior

접두사 화이트리스트로 서버 전용 값이 번들에 새는 것을 기본으로 막고, 빌드 때 정적으로 치환해 tree-shaking을 얻는다. 대신 런타임에 값을 바꿀 수 없고, 노출된 `VITE_` 값은 비밀이 될 수 없다.

## body-beginner

Vite 환경 변수는 옷장 서랍과 비슷해요. "개발용" 서랍에는 내 컴퓨터의 백엔드 주소를, "배포용" 서랍에는 실제 서버 주소를 넣어 두면, Vite가 지금 상황에 맞는 서랍을 열어 줘요. 서랍은 `.env.development`, `.env.production` 같은 파일이에요. 코드에서는 `import.meta.env.VITE_API_BASE_URL`처럼 꺼내 써요. 다만 이름이 `VITE_`로 시작하는 값만 화면 코드로 넘어와요. 그리고 이 값은 브라우저에 그대로 실리기 때문에 비밀번호나 API 키를 넣으면 안 돼요. 프론트엔드가 백엔드 주소를 알아야 할 때 처음 보게 돼요.

## 용어
- 환경 변수: 코드 밖에서 넣어 주는 설정 값이에요.
- 모드: 지금이 개발(`development`)인지 배포(`production`)인지 같은 상황 이름이에요.
- 번들: 브라우저로 보내기 위해 하나로 묶은 결과 파일이에요.

## body-junior

## 파일을 읽는 순서
- `.env`와 `.env.local`은 항상 읽고, `.env.[mode]`와 `.env.[mode].local`은 그 모드일 때만 읽는다.
- 같은 이름이면 모드 전용 파일이 공통 파일을 덮는다. 공통 파일에만 있는 변수는 그대로 쓸 수 있다.
- Vite를 실행할 때 이미 설정된 환경 변수가 가장 우선이고 `.env` 파일이 덮어쓰지 않는다.

## 왜 이 순서인가
공통 값은 `.env`에, 환경별 차이는 `.env.[mode]`에, 내 PC에서만 쓸 값은 `.local`에 두면 겹치는 부분만 덮어쓰는 구조가 된다. CI나 배포 환경에서 실제 환경 변수로 넣은 값이 가장 강한 것도 같은 이유다.

## 모드와 NODE_ENV
- 둘은 다른 개념이다. `vite build --mode staging`은 `.env.staging`을 읽지만 `NODE_ENV`는 `production`으로 남는다.
- 반대로 `NODE_ENV=development vite build`는 `NODE_ENV`만 바꾸고 모드는 `production`이다.

## 주의
- `import.meta.env.VITE_TIMEOUT === 3000`은 항상 거짓이다. 값이 문자열이므로 `Number()`로 바꾼다.
- TypeScript에서 자동 완성이 필요하면 `src/vite-env.d.ts`에서 `ImportMetaEnv`를 확장한다. 그 파일에 `import` 문이 있으면 확장이 동작하지 않는다.

## body-senior

## 설계 의도
`VITE_` 접두사는 노출할 변수를 명시적으로 고르게 하는 장치다. 같은 `.env`에 서버 전용 값이 섞여 있어도 접두사가 없으면 클라이언트에 실리지 않는다. 값은 빌드 때 정적으로 치환되므로 `if (import.meta.env.DEV)` 같은 분기가 운영 번들에서 제거된다. 대가는 빌드 결과에 값이 박힌다는 점이다. 배포 후 값을 바꾸려면 다시 빌드해야 하고, 노출된 값은 비밀로 취급할 수 없다.

## 다른 선택지
- `envPrefix`로 접두사를 바꿀 수 있다. 접두사를 넓히면 그만큼 새어 나갈 범위도 넓어진다.
- HTML에서는 `%VITE_APP_TITLE%` 형식으로 값을 넣을 수 있다. 없는 이름은 JS와 달리 `undefined`가 아니라 그대로 남는다.

## 위험
- 비밀값은 백엔드나 서버리스 함수에 두라는 것이 문서의 권고다. 프론트엔드에서 외부 API를 직접 부르려고 키를 `VITE_`로 두는 AI 코드는 키를 공개하는 것과 같다.
- 변수 확장(dotenv-expand)에서 뒤에 정의된 변수를 먼저 참조하는 방식은 Vite에서는 되지만 셸이나 docker compose에서는 안 된다. 문서도 이 패턴을 피하라고 한다.

## example

```text
# .env  (모든 모드 공통, 커밋해도 되는 값만)
VITE_APP_TITLE=WayCode

# .env.development  (npm run dev)
VITE_API_BASE_URL=http://localhost:8080
VITE_TIMEOUT_MS=5000

# .env.production  (npm run build)
VITE_API_BASE_URL=https://api.example.com
VITE_TIMEOUT_MS=10000

# 이렇게 쓰면 안 된다: 번들에 그대로 실려 브라우저에서 보인다
# VITE_OPENAI_API_KEY=sk-...
```

```js
// src/api/config.js
const env = import.meta.env;

export const apiConfig = {
  baseUrl: env.VITE_API_BASE_URL,
  // 값은 항상 문자열이므로 숫자로 바꾼다
  timeoutMs: Number(env.VITE_TIMEOUT_MS ?? '5000'),
  title: env.VITE_APP_TITLE,
};

if (env.DEV) {
  // 빌드(production) 결과에서는 이 분기가 제거된다
  console.log('mode:', env.MODE, 'api:', apiConfig.baseUrl);
}

// VITE_ 접두사가 없는 변수는 클라이언트에서 undefined다
// console.log(env.DB_PASSWORD); // undefined
```
