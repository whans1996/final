---
name: axios 인터셉터 (요청·응답 가로채기)
category: javascript
difficulty: JUNIOR
reference: https://axios.rest/pages/advanced/interceptors
prereq: axios 인스턴스와 기본 설정 (axios.create), Refresh 토큰과 Access 토큰 재발급
---

## summary

axios 인터셉터는 요청이 나가기 직전과 응답이 호출한 쪽에 돌아가기 직전에 끼어드는 함수다. 토큰 붙이기, 공통 오류 변환, 만료된 토큰 재발급 뒤 재시도처럼 모든 요청에 같은 규칙을 적용할 때 쓴다.

## body

## 핵심
- `인스턴스.interceptors.request.use(성공 함수, 실패 함수)`의 성공 함수는 요청 설정(config)을 받아 고친 뒤 **반드시 돌려준다**. Promise를 돌려도 되므로 토큰을 비동기로 읽을 수 있다.
- `interceptors.response.use(성공 함수, 실패 함수)`의 성공 함수는 `validateStatus`를 통과한 응답을, 실패 함수는 거부된 오류를 받는다. 실패 함수가 값을 돌려주면 호출한 쪽에는 성공으로, `Promise.reject`를 돌려주면 실패로 전달된다.
- 요청 인터셉터는 **나중에 등록한 것부터**, 응답 인터셉터는 **등록한 순서대로** 실행된다.
- `use`가 돌려준 값을 `eject`에 넘기면 그 인터셉터 하나를 뗀다. `clear()`는 한 방향의 인터셉터를 모두 뗀다.
- 인터셉터는 인스턴스마다 따로 붙는다. 자기 서버용 인스턴스에 단 토큰 인터셉터는 다른 인스턴스 요청에 끼어들지 않는다.

## 주의
- 응답 실패 함수에서 같은 요청을 다시 보낼 때는 재시도 표시를 남긴다. 표시가 없으면 재시도도 401을 받을 때 끝없이 반복한다.
- 실패 함수는 401만 받는 것이 아니다. 네트워크 오류, 시간 초과, 취소도 들어오므로 처리하지 않을 오류는 그대로 거부해 넘긴다.

## summary-beginner

인터셉터는 회사 우편실 직원이에요. 나가는 편지마다 회사 도장(토큰)을 찍어 주고, 돌아온 답장에 "도장이 낡았어요"라고 적혀 있으면 새 도장을 받아 다시 보내 줘요. 직원 한 명이 다 하니까 편지 쓰는 사람은 신경 쓰지 않아도 돼요.

## summary-junior

요청 인터셉터는 config를 받아 헤더 등을 고친 뒤 돌려주고, 응답 인터셉터의 실패 함수는 오류를 보고 거부를 이어 가거나 다시 요청해 결과를 돌려준다. 요청 쪽은 나중 등록 순, 응답 쪽은 등록 순으로 돈다.

## summary-senior

인터셉터는 인스턴스에 붙는 요청·응답 미들웨어 사슬이다. 인증과 오류 정책을 화면 코드 밖으로 빼는 대신, 숨은 재시도와 순서 의존이 생기므로 무한 반복·동시 재발급·되돌려줄 오류의 범위를 명시해야 한다.

## body-beginner

회사에서 편지를 보내는 과정을 떠올려 보세요. 직원들은 편지만 써서 우편실에 넘겨요. 우편실 직원은 나가는 편지마다 회사 도장(로그인 토큰)을 찍어서 보내요. 도장을 직원마다 직접 찍게 하면 누군가는 꼭 잊어버리겠죠.

답장이 돌아올 때도 우편실을 거쳐요. 답장에 "도장 유효기간이 지났어요(401)"라고 적혀 있으면, 우편실 직원이 새 도장을 받아 와서 같은 편지를 한 번 더 보내요. 편지를 쓴 직원은 이 일이 있었는지도 모르고 최종 답장만 받아요.

여기서 우편실 직원이 인터셉터예요. 나가는 길에 끼어드는 것이 요청 인터셉터, 돌아오는 길에 끼어드는 것이 응답 인터셉터예요. 다시 보낼 때는 "이미 한 번 다시 보냄" 표시를 붙여서, 새 도장으로도 안 되면 더 이상 반복하지 않고 로그인 화면으로 안내해요.

## 용어
- 인터셉터: 중간에서 가로채 확인하거나 고치는 함수예요
- 토큰: 로그인했다는 증명서 같은 문자열이에요. 요청 헤더에 실어 보내요
- 401: "로그인이 필요해요"라는 뜻의 상태 코드예요
- 재발급: 유효기간이 지난 토큰 대신 새 토큰을 받는 일이에요
- 재시도: 실패한 요청을 같은 내용으로 한 번 더 보내는 일이에요

## 언제 보게 되나
왜이코드 FE의 `src/api/http.js`에 인터셉터가 두 개 있어요. 요청 인터셉터는 로그인 스토어의 토큰을 `Authorization` 헤더에 붙이고, 응답 인터셉터는 `AUTH_401`을 받으면 토큰을 한 번 재발급한 뒤 원래 요청을 다시 보내요.

## body-junior

## 순서 (예제 `demo`)
1. `fakeServer` 어댑터는 `Bearer fresh` 토큰만 200으로 답하고 나머지는 `AUTH_401` 본문의 401로 답한다. 직접 만든 어댑터는 상태 코드를 판정하지 않으므로, 실제 어댑터처럼 `validateStatus`를 보고 `AxiosError`를 던진다.
2. 요청 인터셉터는 보낼 때마다 `auth.accessToken`을 읽어 헤더에 붙인다. 처음에는 `expired`가 붙는다.
3. `Promise.all`로 두 요청을 동시에 보낸다. 둘 다 401로 거부되어 응답 인터셉터의 실패 함수로 들어간다.
4. 실패 함수는 `AUTH_401`이 아니거나 `config.retried`가 이미 참이면 그대로 거부한다. 아니면 `refreshing`에 재발급 Promise가 있는지 본다. 먼저 온 요청이 재발급을 시작하고, 뒤에 온 요청은 같은 Promise를 기다린다.
5. 재발급이 끝나면 `retried`를 켠 `config`를 `http(config)`로 다시 보낸다. 요청 인터셉터를 다시 거치므로 새 토큰 `fresh`가 붙고 200을 받는다.
6. 결과로 재발급은 한 번만 일어나고(`refreshCount` 1), 서버 기록에는 401 두 번 뒤 200 두 번이 남는다.

## 핵심
- `use(함수, 실패 함수, { runWhen })`의 `runWhen`이 `false`를 돌려주면 그 요청에는 인터셉터를 건너뛴다. 특정 경로만 처리할 때 쓸 수 있다.
- 요청 인터셉터는 기본으로 비동기 사슬에서 실행된다. 안에서 기다릴 일이 없다면 `{ synchronous: true }`를 줄 수 있다.
- 응답 실패 함수가 `http(config)`의 결과를 돌려주면, 처음 호출한 코드의 `await`는 재시도 결과로 이행된다.

## 주의
- 재발급 API 자체가 401을 받을 때 다시 재발급하지 않도록 인증 경로는 재시도 대상에서 뺀다. 왜이코드는 로그인·재발급 같은 경로를 목록으로 두고 거른다.
- 예제의 공유는 재발급이 진행 중일 때만 통한다. 재발급이 끝난 뒤에 늦게 도착한 401은 재발급을 한 번 더 부른다. 보낸 토큰과 지금 토큰이 다르면 재발급 없이 바로 다시 보내도록 비교를 더할 수 있다.

## body-senior

## 설계 의도
axios는 요청 하나를 "요청 인터셉터들 → 어댑터 → 응답 인터셉터들"로 이어진 Promise 사슬로 처리한다. 인터셉터는 그 사슬에 끼우는 고리라서, 화면 코드를 고치지 않고 인증·로깅·오류 변환 정책을 더하거나 뺄 수 있다. 요청 쪽을 역순으로 돌리는 것도 이 사슬 구성 방식에서 나온다: 나중에 붙인 고리가 어댑터에서 더 먼 앞쪽에 놓인다.

## 대가
- 숨은 동작: 화면 코드에서는 요청이 한 번 나간 것처럼 보이지만 실제로는 재발급과 재시도가 끼어 있다. 응답이 느린 원인을 찾을 때 인터셉터부터 봐야 한다는 사실을 팀이 알아야 한다.
- 동시 재발급: 토큰이 만료된 순간 요청 여러 개가 함께 401을 받으면 재발급도 여러 번 나간다. Refresh 토큰을 회전시키는 서버라면 두 번째 재발급이 이미 무효가 된 토큰을 써서 실패한다. 진행 중인 재발급 Promise 하나를 공유해야 한다. 왜이코드는 이 공유를 인터셉터가 아니라 auth 스토어의 `refresh()` 안에 두었다.
- 순서 의존: 인터셉터가 여러 개면 등록 순서가 동작을 바꾼다. 한 인스턴스의 인터셉터는 한 파일에서 등록한다.

## 다른 선택지
- API 함수 안에서 직접 처리: 동작이 눈에 보이지만 함수마다 같은 코드를 반복하고 빠뜨리기 쉽다.
- 만료 시각을 보고 요청 전에 미리 재발급: 401 왕복이 줄지만 서버와 브라우저 시계 차이를 다뤄야 한다. 401을 받은 뒤 재발급하는 방식과 함께 쓰기도 한다.

## 위험
재시도 대상을 넓게 잡으면 POST 같은 변경 요청이 두 번 처리될 수 있다. 401은 서버가 요청을 처리하기 전에 거절한 경우라 재시도가 안전하지만, 시간 초과나 5xx는 서버에서 이미 처리됐을 수 있다. 인증 오류 외의 자동 재시도는 조회 요청이나 멱등한 요청으로 한정한다.

## example

```js
import axios, { AxiosError } from 'axios';

const auth = { accessToken: 'expired', refreshCount: 0 };
// 가짜 재발급 API (실제로는 /auth/refresh 호출)
async function refreshToken() {
  auth.refreshCount += 1;
  auth.accessToken = 'fresh';
}

// 가짜 서버: fresh 토큰만 통과. 직접 만든 어댑터는 상태 판정을 하지 않으므로 validateStatus를 직접 본다
const log = [];
async function fakeServer(config) {
  const ok = config.headers.Authorization === 'Bearer fresh';
  log.push(`${config.url} ${ok ? 200 : 401}`);
  const response = ok
    ? { data: { url: config.url }, status: 200, statusText: 'OK', headers: {}, config }
    : { data: { code: 'AUTH_401', message: '로그인이 필요합니다.' }, status: 401, statusText: 'Unauthorized', headers: {}, config };
  if (config.validateStatus(response.status)) return response;
  throw new AxiosError('인증 실패', AxiosError.ERR_BAD_REQUEST, config, null, response);
}

const http = axios.create({ baseURL: '/api', adapter: fakeServer });

// 요청 인터셉터: 보낼 때마다 지금 토큰을 읽어 붙인다
http.interceptors.request.use((config) => {
  if (auth.accessToken) config.headers.Authorization = `Bearer ${auth.accessToken}`;
  return config;
});

// 응답 인터셉터: AUTH_401이면 재발급을 한 번만 하고 원래 요청을 다시 보낸다
let refreshing = null;
http.interceptors.response.use(
  (response) => response,
  async (error) => {
    const { config, response } = error;
    if (response?.data?.code !== 'AUTH_401' || config.retried) return Promise.reject(error);
    refreshing ??= refreshToken().finally(() => {
      refreshing = null;
    });
    await refreshing; // 동시에 401을 받은 요청들이 같은 재발급을 기다린다
    config.retried = true;
    return http(config); // 요청 인터셉터를 다시 거쳐 새 토큰이 붙는다
  },
);

async function demo() {
  const [cards, today] = await Promise.all([http.get('/concepts'), http.get('/learning/today')]);
  console.log(cards.data, today.data); // { url: '/concepts' } { url: '/learning/today' }
  console.log(auth.refreshCount); // 1
  console.log(log); // [ '/concepts 401', '/learning/today 401', '/concepts 200', '/learning/today 200' ]
}

demo();
```
